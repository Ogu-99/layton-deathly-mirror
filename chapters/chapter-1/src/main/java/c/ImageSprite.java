package c;

import com.nttdocomo.ui.Graphics;
import com.nttdocomo.ui.Image;
import com.nttdocomo.ui.Palette;
import com.nttdocomo.ui.PalettedImage;
import com.nttdocomo.ui.util3d.FastMath;

/**
 * A scene node that draws a borrowed image or a region of a sprite sheet.
 *
 * Opacity is set on the image itself. Sprites that share an image also
 * share its opacity.
 */
public final class ImageSprite extends DrawableNode {
    private Image image = null;
    /** Local palette copy applied before each untransformed draw, or null. */
    public Palette palette = null;
    private int alignment;
    private int alignmentOffsetX;
    private int sourceX;
    private int sourceY;
    private int width;
    private int height;
    private int flipMode;
    private boolean cropped;
    private int pivotX;
    private int pivotY;
    private float scaleX;
    private float scaleY;
    private float angleDegrees;
    private boolean transformed;
    private int[] transformMatrix = null;
    private int framesPerLoop = 0;
    private int frameIndex = 0;
    private int loopPauseDraws = 0;
    private int pauseDraws = 0;
    private int frameDurationDraws = 4;
    private int frameDraws = 0;
    // Nothing in chapter 1 sets a custom sequence. Sheets play in cell order.
    private int[] frameSequence = null;
    private boolean waitingBetweenLoops = false;
    private boolean animated = false;
    private boolean customFrameSequence = false;

    private ImageSprite() {
        super.x = 0;
        super.y = 0;
        this.pivotX = 0;
        this.pivotY = 0;
        this.scaleX = 1.0F;
        this.scaleY = 1.0F;
        this.angleDegrees = 0.0F;
        this.transformed = false;
        super.alpha = 255;
    }

    /** Borrow an image. Only this factory allocates a transform matrix. */
    public static ImageSprite create(Image image) {
        ImageSprite sprite = new ImageSprite();
        sprite.transformMatrix = new int[6];
        sprite.setImage(image);
        sprite.setAlignment(0);
        sprite.setFlipMode(0);
        sprite.palette = null;

        return sprite;
    }

    /**
     * Borrow a paletted image and copy its palette for local color changes.
     *
     * This factory does not allocate a transform matrix. Do not call
     * {@link #setAngle} or {@link #setPivot} on the result.
     */
    public static ImageSprite createPaletted(PalettedImage image) {
        ImageSprite sprite = new ImageSprite();
        sprite.setImage(image);
        Palette sourcePalette = image.getPalette();
        sprite.palette = new Palette(sourcePalette.getEntryCount());

        for (int index = 0; index < sourcePalette.getEntryCount(); index++) {
            sprite.palette.setEntry(index, sourcePalette.getEntry(index));
        }

        sprite.setAlignment(0);
        sprite.setFlipMode(0);

        return sprite;
    }

    /**
     * Borrow the same image and copy position, alignment and flip mode.
     *
     * The palette is copied if present. Cropping and playback state are not
     * copied. The new sprite has no transform matrix, so it cannot rotate.
     */
    public static ImageSprite copyImagePlacement(ImageSprite source) {
        ImageSprite copy = new ImageSprite();
        copy.setImage(source.image);
        copy.setAlignment(source.alignment);
        copy.setFlipMode(source.flipMode);
        copy.x = source.x;
        copy.y = source.y;
        if (source.palette != null) {
            Palette sourcePalette = source.palette;
            copy.palette = new Palette(sourcePalette.getEntryCount());

            for (int index = 0; index < sourcePalette.getEntryCount(); index++) {
                copy.palette.setEntry(index, sourcePalette.getEntry(index));
            }
        }

        return copy;
    }

    @Override
    protected final void draw(Graphics graphics, int parentX, int parentY) {
        if (image == null) {
            return;
        }

        graphics.setFlipMode(flipMode);
        if (transformed) {
            updateTransform(parentX, parentY);
            if (cropped) {
                graphics.drawImage(image, transformMatrix, sourceX, sourceY, width, height);
                advanceAnimation();
            } else {
                graphics.drawImage(image, transformMatrix);
            }
        } else {
            // Palette overrides apply only to the untransformed drawing path.
            if (palette != null) {
                ((PalettedImage)image).setPalette(palette);
            }

            int drawX = parentX + x + alignmentOffsetX;
            int drawY = parentY + y;
            if (cropped) {
                graphics.drawImage(image, drawX, drawY, sourceX, sourceY, width, height);
                advanceAnimation();
            } else {
                graphics.drawImage(image, drawX, drawY);
            }
        }

        graphics.setFlipMode(0);
    }

    private void updateTransform(int parentX, int parentY) {
        float cosine = FastMath.cos(angleDegrees);
        float sine = FastMath.sin(angleDegrees);

        // DoJa takes a row-major 2x3 affine matrix. A value of 4096 is 1.0.
        transformMatrix[0] = (int)(4096.0F * cosine * scaleX);
        transformMatrix[1] = (int)(4096.0F * -sine * scaleY);
        float translateX = (float)x + parentX + alignmentOffsetX + pivotX
            - pivotX * cosine * scaleX + pivotY * sine * scaleY;
        transformMatrix[2] = (int)(4096.0F * translateX);
        transformMatrix[3] = (int)(4096.0F * sine * scaleX);
        transformMatrix[4] = (int)(4096.0F * cosine * scaleY);
        float translateY = (float)y + parentY + pivotY
            - pivotX * sine * scaleX - pivotY * cosine * scaleY;
        transformMatrix[5] = (int)(4096.0F * translateY);
    }

    /**
     * Set rotation in degrees and enable transformed drawing.
     *
     * The sprite must come from {@link #create}. Other sprites have no
     * transform matrix and fail on the next draw.
     */
    public final void setAngle(float degrees) {
        this.angleDegrees = degrees;
        this.transformed = true;
    }

    /** Set the rotation pivot in local pixels. See {@link #setAngle}. */
    public final void setPivot(int x, int y) {
        this.pivotX = x;
        this.pivotY = y;
        this.transformed = true;
    }

    /**
     * Draw only this rectangle of the image, given in image pixels.
     *
     * The rectangle size becomes the sprite size. A running sheet animation
     * stays active and overwrites this rectangle.
     */
    public final void setSourceRegion(int x, int y, int width, int height) {
        this.sourceX = x;
        this.sourceY = y;
        this.width = width;
        this.height = height;
        this.cropped = true;
        this.setAlignment(this.alignment);
    }

    @Override
    public final int getWidth() {
        return this.width;
    }

    @Override
    public final int getHeight() {
        return this.height;
    }

    /**
     * Borrow a new image and reset the sprite size to the full image.
     *
     * A null image draws nothing. Cropping and animation flags stay unchanged.
     * The sprite's current alpha is applied to the image. Other sprites may
     * share that image. Creating a sprite therefore resets the image to full
     * opacity.
     */
    public final void setImage(Image image) {
        this.image = image;
        if (image != null) {
            this.width = image.getWidth();
            this.height = image.getHeight();
        } else {
            this.width = 0;
            this.height = 0;
        }

        this.setAlignment(this.alignment);
        this.setAlpha(super.alpha);
    }

    /** Anchor x at the left edge (0), center (1) or right edge (2). */
    public final void setAlignment(int alignment) {
        this.alignment = alignment;
        this.alignmentOffsetX = 0;
        if (this.alignment == 1) {
            this.alignmentOffsetX = this.alignmentOffsetX - this.getWidth() / 2;
        } else if (this.alignment == 2) {
            this.alignmentOffsetX = this.alignmentOffsetX - this.getWidth();
        }
    }

    /** Set the DoJa flip mode used for every draw of this sprite. */
    public final void setFlipMode(int flipMode) {
        this.flipMode = flipMode;
    }

    /** Return the DoJa flip mode last set. The default is 0. */
    public final int getFlipMode() {
        return this.flipMode;
    }

    /**
     * Start cycling through equal-size cells of the image sheet.
     *
     * The rectangle is the first cell in pixels. One loop covers the cells
     * in the first row. Later cells start from the sheet origin. All callers
     * pass 0 for x and y. Existing playback counters are retained. Each
     * cropped draw advances the animation after displaying it. Timing comes
     * from {@link #setAnimationTiming}.
     */
    public final void startSheetAnimation(int x, int y, int width, int height) {
        this.sourceX = x;
        this.sourceY = y;
        this.width = width;
        this.height = height;
        this.cropped = true;
        this.animated = true;
        this.customFrameSequence = false;
        this.setAlignment(this.alignment);
        this.framesPerLoop = this.image.getWidth() / this.width;
    }

    /**
     * Set the pause between loops and the draws per frame.
     *
     * A positive pause holds the first frame for {@code loopPauseDraws + 1}
     * extra draws before its normal frame time. Zero skips the pause.
     * A negative value holds the first frame for one extra draw.
     */
    public final void setAnimationTiming(int loopPauseDraws, int frameDurationDraws) {
        this.loopPauseDraws = loopPauseDraws;
        this.frameDurationDraws = frameDurationDraws;
    }

    private void advanceAnimation() {
        if (!animated) {
            return;
        }

        if (waitingBetweenLoops) {
            // The pause lasts one draw longer than the configured count.
            pauseDraws++;
            if (pauseDraws > loopPauseDraws) {
                pauseDraws = 0;
                waitingBetweenLoops = false;
            }

            return;
        }

        frameDraws++;
        if (frameDraws < frameDurationDraws) {
            return;
        }

        frameDraws = 0;
        frameIndex++;
        if (frameIndex >= framesPerLoop) {
            frameIndex = 0;
            if (customFrameSequence) {
                sourceX = width * frameSequence[frameIndex];
            } else {
                sourceX = 0;
            }

            if (loopPauseDraws != 0) {
                waitingBetweenLoops = true;
            }
        } else if (customFrameSequence) {
            sourceX = width * frameSequence[frameIndex];
        } else {
            sourceX = frameIndex * width;
        }

        sourceY = 0;
        if (sourceX >= image.getWidth()) {
            sourceY += height;
            sourceX -= image.getWidth();
        }
    }

    /** Set opacity on the shared image. A null image resets alpha to 255. */
    @Override
    public final void setAlpha(int alpha) {
        if (this.image != null) {
            super.alpha = alpha;
            this.image.setAlpha(alpha);
        } else {
            super.alpha = 255;
        }
    }

    /** Advance the fade and set the image alpha. The image must not be null. */
    @Override
    protected final void updateFade(Graphics graphics) {
        if (super.fadeState != 0) {
            if (super.fadeState == 3) {
                if (++super.fadeFrame == super.fadeFrames) {
                    super.fadeState = 4;
                }

                super.alpha = 255 * super.fadeFrame / super.fadeFrames;
            } else if (super.fadeState == 1) {
                if (++super.fadeFrame == super.fadeFrames) {
                    super.fadeState = 2;
                    super.alpha = 0;
                } else {
                    super.alpha = 255 - 255 * super.fadeFrame / super.fadeFrames;
                }
            } else {
                super.fadeState = 0;
            }

            this.image.setAlpha(super.alpha);
        }
    }

    /**
     * Replace the first palette entries with DoJa color values.
     *
     * A sprite without a palette ignores the colors.
     */
    public final void setPaletteEntries(int[] colors) {
        if (this.palette != null) {
            for (int index = 0; index < colors.length; index++) {
                this.palette.setEntry(index, colors[index]);
            }
        }
    }

    /** Drop borrowed image references and local state without disposal. */
    public final void release() {
        this.image = null;
        this.palette = null;
        this.transformMatrix = null;
        this.frameSequence = null;
    }
}
