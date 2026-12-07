package c;

import com.nttdocomo.ui.Graphics;
import com.nttdocomo.ui.Image;

/**
 * A scene node that plays the animations of one sprite bundle object.
 *
 * Each frame draws up to four image parts. The images belong to the
 * {@link SpriteBundle} and are shared with other sprites from that bundle.
 */
public final class AnimatedSprite extends DrawableNode {
    SpriteAnimations animations;
    SpriteParts parts;
    private int frameIndex;
    private int elapsedDraws;
    private int playbackMode;
    private int endMode;
    private int completedLoops;
    // Nothing sets this value. Zero makes finite playback run once.
    private int loopLimit;
    private int animationIndex;
    private Image[] partImages;
    private int alignment;
    private int alignmentOffsetX;
    private int[] sourceX;
    private int[] sourceY;
    private int[] partWidths;
    private int[] partHeights;
    private int[] offsetX;
    private int[] offsetY;
    private int partCount;
    private int flipMode;

    private AnimatedSprite() {
        super.x = 0;
        super.y = 0;
        this.partImages = new Image[4];
        this.sourceX = new int[4];
        this.sourceY = new int[4];
        this.partWidths = new int[4];
        this.partHeights = new int[4];
        this.offsetX = new int[4];
        this.offsetY = new int[4];
        super.alpha = 255;
    }

    /**
     * Create a looping sprite at animation 0 of the given tables.
     *
     * Each frame may use at most four parts. The tables and their part
     * images stay shared with the bundle.
     */
    public static AnimatedSprite create(SpriteAnimations animations) {
        AnimatedSprite sprite = new AnimatedSprite();
        sprite.animations = animations;
        sprite.parts = animations.getParts();
        sprite.playbackMode = 1;

        return sprite;
    }

    private void loadPart(int slot, int partIndex) {
        this.partImages[slot] = this.parts.getImage(partIndex);
        this.sourceX[slot] = this.parts.getRegionValue(partIndex, 1);
        this.sourceY[slot] = this.parts.getRegionValue(partIndex, 2);
        this.partWidths[slot] = this.parts.getRegionValue(partIndex, 3);
        this.partHeights[slot] = this.parts.getRegionValue(partIndex, 4);
        this.offsetX[slot] = this.animations.getFrameValue(this.animationIndex, this.frameIndex, slot * 3 + 1);
        this.offsetY[slot] = this.animations.getFrameValue(this.animationIndex, this.frameIndex, slot * 3 + 2);
        this.setAlignment(this.alignment);
    }

    /**
     * Select an animation and reset its frame and loop clock.
     *
     * An index beyond the table is ignored. The playback mode stays unchanged.
     */
    public final void setAnimation(int animationIndex) {
        if (animationIndex < this.animations.getAnimationCount()) {
            this.animationIndex = animationIndex;
            this.elapsedDraws = 0;
            this.frameIndex = 0;
        }
    }

    /**
     * Set playback using the flags found in event scripts.
     *
     * The low nibble is 0 for stopped, 1 for looping or 2 for finite playback.
     * The next nibble applies when finite playback ends. Zero returns to
     * the first frame. A value of 0x10 holds the last frame. Other values
     * are not valid. A third nibble of 1 (0x100) resets the frame and clock.
     * For example, 0x112 restarts playback and holds the last frame when
     * playback ends. The loop count is cleared on every call.
     */
    public final void setPlayback(int flags) {
        if ((flags & 3840) == 256) {
            this.frameIndex = 0;
            this.elapsedDraws = 0;
        }

        this.completedLoops = 0;
        this.playbackMode = flags & 15;
        this.setEndMode(flags);
    }

    private void setEndMode(int flags) {
        this.endMode = flags & 240;
    }

    @Override
    protected final void draw(Graphics graphics, int parentX, int parentY) {
        if (this.partImages != null) {
            this.prepareFrame();
            graphics.setFlipMode(this.flipMode);
            for (int slot = 0; slot < this.partCount; slot++) {
                int partX = this.offsetX[slot];
                if (this.flipMode == 1 && slot != 0) {
                    // Attached parts mirror around the first part's width.
                    partX = this.partWidths[0] - partX - this.partWidths[slot];
                }

                graphics.drawImage(
                    this.partImages[slot],
                    parentX + super.x + this.alignmentOffsetX + partX,
                    parentY + super.y + this.offsetY[slot],
                    this.sourceX[slot],
                    this.sourceY[slot],
                    this.partWidths[slot],
                    this.partHeights[slot]
                );
            }

            graphics.setFlipMode(0);
        }
    }

    // Cache this frame before advancing the state used by the next draw.
    private void prepareFrame() {
        this.partCount = this.animations.getPartCount(this.animationIndex, this.frameIndex);

        for (int slot = 0; slot < this.partCount; slot++) {
            this.loadPart(slot, this.animations.getFrameValue(this.animationIndex, this.frameIndex, slot * 3));
        }

        // Thresholds use the loop clock. The clock does not reset per frame.
        // A stopped sprite past a threshold keeps its frame. Its clock steps
        // back one draw on each such draw instead.
        if (this.elapsedDraws >= this.animations.getFrameEndDraw(this.animationIndex, this.frameIndex)) {
            this.frameIndex++;
            if (this.playbackMode == 0) {
                this.frameIndex--;
                this.elapsedDraws--;
            }

            if (this.frameIndex >= this.animations.getFrameCount(this.animationIndex)) {
                if (this.playbackMode == 1) {
                    this.frameIndex = 0;
                    this.elapsedDraws = 0;
                } else if (this.playbackMode == 2) {
                    this.completedLoops++;
                    if (this.completedLoops < this.loopLimit) {
                        this.frameIndex = 0;
                        this.elapsedDraws = 0;
                    } else {
                        this.playbackMode = 0;
                        if (this.endMode == 0) {
                            this.frameIndex = 0;
                            this.elapsedDraws = 0;
                        } else if (this.endMode == 16) {
                            this.frameIndex--;
                            this.elapsedDraws--;
                        }
                    }
                }
            }
        }

        if (this.playbackMode != 0) {
            this.elapsedDraws++;
        }
    }

    /** Return the first part's width in the current frame, in pixels. */
    @Override
    public final int getWidth() {
        int part = animations.getFrameValue(animationIndex, frameIndex, 0);
        return parts.getRegionValue(part, 3);
    }

    /** Return the first part's height in the current frame, in pixels. */
    @Override
    public final int getHeight() {
        int part = animations.getFrameValue(animationIndex, frameIndex, 0);
        return parts.getRegionValue(part, 4);
    }

    // Mode 1 centers the sprite on x and mode 2 puts its right edge at x.
    // Only loadPart calls this method with the stored mode. Nothing changes
    // that mode from 0, so chapter 1 sprites stay left aligned.
    private void setAlignment(int alignment) {
        this.alignment = alignment;
        this.alignmentOffsetX = 0;
        if (this.alignment == 1) {
            this.alignmentOffsetX = this.alignmentOffsetX - this.getWidth() / 2;
        } else if (this.alignment == 2) {
            this.alignmentOffsetX = this.alignmentOffsetX - this.getWidth();
        }
    }

    /** Set the DoJa flip mode. Mode 1 also mirrors attached part positions. */
    public final void setFlipMode(int flipMode) {
        this.flipMode = flipMode;
    }

    /** Return the DoJa flip mode last set. The default is 0. */
    public final int getFlipMode() {
        return this.flipMode;
    }

    /**
     * Set opacity from 0 to 255 on the part images this sprite has loaded.
     *
     * Parts load when the sprite draws. Before the first draw this call only
     * stores the value. The images are shared. Other sprites that use them
     * also change opacity.
     */
    @Override
    public final void setAlpha(int alpha) {
        super.alpha = alpha;

        for (int slot = 0; slot < this.partImages.length; slot++) {
            if (this.partImages[slot] != null) {
                this.partImages[slot].setAlpha(alpha);
            }
        }
    }

    /** Advance the fade and apply the new alpha to the shared part images. */
    @Override
    protected final void updateFade(Graphics graphics) {
        if (super.fadeState != 0) {
            if (super.fadeState == 3) {
                if (++super.fadeFrame == super.fadeFrames) {
                    super.fadeState = 4;
                }

                super.alpha = 255 * super.fadeFrame / super.fadeFrames;
            } else if (super.fadeState == 1) {
                if (super.fadeFrame == super.fadeFrames) {
                    super.fadeState = 2;
                    super.alpha = 0;
                } else {
                    super.alpha = 255 - 255 * super.fadeFrame / super.fadeFrames;
                    super.fadeFrame++;
                }
            } else {
                super.fadeState = 0;
            }

            this.setAlpha(super.alpha);
        }
    }

    /** Return the selected animation index. */
    public final int getAnimation() {
        return this.animationIndex;
    }

    /** Select the last frame without changing the clock or playback mode. */
    public final void seekLastFrame() {
        this.frameIndex = this.animations.getFrameCount(this.animationIndex) - 1;
    }
}
