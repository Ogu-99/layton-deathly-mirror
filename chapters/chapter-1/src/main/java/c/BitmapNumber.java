package c;

import com.nttdocomo.ui.Graphics;
import com.nttdocomo.ui.Image;

/** Fixed-width digit slots drawn from an image sheet. */
public final class BitmapNumber extends DrawableNode {
    private int alignment;
    private int alignmentOffsetX;
    private Image image;
    private int glyphWidth;
    private int glyphHeight;
    private int glyphsPerRow;
    private String alphabet;
    private int minusGlyphIndex;
    private int textWidth;
    private int textHeight;
    private int extraGapPixels;
    private int[] glyphIndices;

    private BitmapNumber() {
    }

    /**
     * Create one slot for each character of the text from a borrowed image.
     *
     * Cell sizes are pixels. {@code glyphsPerRow} is the number of cells in
     * a sheet row. Digits map to cells 0 through 9 in reading order. Slots
     * are one pixel apart.
     */
    public static BitmapNumber create(Image image, int glyphWidth, int glyphHeight, int glyphsPerRow, String text) {
        BitmapNumber number = new BitmapNumber();
        number.configure(image, glyphWidth, glyphHeight, glyphsPerRow, "0123456789", -1, 0);
        number.setText(text);
        number.setAlignment(0);

        return number;
    }

    /**
     * Create one slot for each character of the text from a borrowed image.
     *
     * The arguments are as in the overload without a gap. The extra gap in
     * pixels adds to the one-pixel space between slots.
     */
    public static BitmapNumber create(
        Image image,
        int glyphWidth,
        int glyphHeight,
        int glyphsPerRow,
        String text,
        int extraGapPixels
    ) {
        BitmapNumber number = new BitmapNumber();
        number.configure(image, glyphWidth, glyphHeight, glyphsPerRow, "0123456789", -1, extraGapPixels);
        number.setText(text);
        number.setAlignment(0);

        return number;
    }

    /**
     * Create slots from the decimal text of a value using a borrowed image.
     *
     * The arguments are as in the overload for text. A negative value gets
     * a blank slot for its minus sign.
     */
    public static BitmapNumber create(Image image, int glyphWidth, int glyphHeight, int glyphsPerRow, int value) {
        BitmapNumber number = new BitmapNumber();
        number.configure(image, glyphWidth, glyphHeight, glyphsPerRow, "0123456789", -1, 0);
        number.setText(Integer.toString(value));
        number.setAlignment(0);

        return number;
    }

    private void configure(
        Image image,
        int glyphWidth,
        int glyphHeight,
        int glyphsPerRow,
        String alphabet,
        int minusGlyphIndex,
        int extraGapPixels
    ) {
        this.image = image;
        this.glyphWidth = glyphWidth;
        this.glyphHeight = glyphHeight;
        this.glyphsPerRow = glyphsPerRow;
        this.textHeight = glyphHeight;
        this.alphabet = alphabet;
        this.minusGlyphIndex = minusGlyphIndex;
        this.extraGapPixels = extraGapPixels;
    }

    /**
     * Replace the slots with one per character of the text.
     *
     * Characters outside 0 through 9 become blank slots. Each character
     * is looked up by its default-charset byte, as in the original.
     */
    public final void setText(String text) {
        byte[] bytes = text.getBytes();
        int length = text.length();
        this.glyphIndices = new int[length];

        for (int index = 0; index < length; index++) {
            this.glyphIndices[index] = this.alphabet.indexOf(bytes[index]);
        }

        this.textWidth = this.glyphWidth * length;
        this.setAlignment(this.alignment);
    }

    /**
     * Right-align a value in the existing slots and blank unused slots.
     *
     * Excess leading digits are dropped. The slot count does not change.
     * A negative value reserves a slot for the minus sign but draws nothing
     * there. The sheet has no minus cell. At least one slot must exist.
     * {@code Integer.MIN_VALUE} keeps Java overflow and draws as blanks.
     */
    public final void setNumber(int value) {
        boolean negative = false;
        int index = this.glyphIndices.length - 1;
        if (value < 0) {
            value = -value;
            negative = true;
        }

        do {
            this.glyphIndices[index] = value % 10;
            value /= 10;
        } while (--index >= 0 && value != 0);

        if (negative && index >= 0) {
            this.glyphIndices[index--] = this.minusGlyphIndex;
        }

        while (index >= 0) {
            this.glyphIndices[index] = -1;
            index--;
        }
    }

    @Override
    protected final void draw(Graphics graphics, int parentX, int parentY) {
        int drawX = parentX + super.x + this.alignmentOffsetX;
        int drawY = parentY + super.y;

        // Slots draw left to right. Slot n sits n * (glyph width + 1 + extra
        // gap) pixels from the start. Blank slots still take their space.
        for (int index = 0; index < this.glyphIndices.length; drawX += this.glyphWidth) {
            int glyph = this.glyphIndices[index];
            if (glyph >= 0) {
                graphics.drawImage(
                    this.image,
                    drawX + index * this.extraGapPixels + index,
                    drawY,
                    glyph % this.glyphsPerRow * this.glyphWidth,
                    glyph / this.glyphsPerRow * this.glyphHeight,
                    this.glyphWidth,
                    this.glyphHeight
                );
            }

            index++;
        }
    }

    /** Return slot widths only. The inter-digit gaps are excluded. */
    @Override
    public final int getWidth() {
        return this.textWidth;
    }

    @Override
    public final int getHeight() {
        return this.textHeight;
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

    /** Advance the fade and apply the new alpha to the shared sheet image. */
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

            this.image.setAlpha(super.alpha);
        }
    }

}
