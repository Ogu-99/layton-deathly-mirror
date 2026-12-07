package c;

import com.nttdocomo.ui.Font;
import com.nttdocomo.ui.Graphics;

/** A phone-font label with alignment and optional shadow or outline. */
public final class TextLabel extends DrawableNode {
    private String text;
    private int textWidth;
    private int color;
    private int decorationColor;
    private int clipX;
    private int clipY;
    private int clipWidth;
    private int clipHeight;
    private int alignment;
    private int alignmentOffsetX;
    private int decoration;
    private int fontVariant = 0;

    private TextLabel() {
        super.x = 0;
        super.y = 0;
        this.textWidth = 0;
        this.alignment = 0;
        this.decoration = 0;
        this.decorationColor = Graphics.getColorOfName(0);
        this.text = "";
        this.clipX = 0;
        this.clipY = 0;
        this.clipWidth = 240;
        this.clipHeight = 240;
    }

    /** Create a black label using font variant 0, the common game font. */
    public static TextLabel create(String text) {
        TextLabel label = new TextLabel();
        label.setText(text);
        label.setColor(0, 0, 0);
        label.fontVariant = 0;
        label.setClip(0, 0, 240, 240);

        return label;
    }

    /** Create a label with font variant 0 and the given color. */
    public static TextLabel create(String text, int red, int green, int blue) {
        TextLabel label = new TextLabel();
        label.setText(text);
        label.setColor(red, green, blue);
        label.fontVariant = 0;
        label.setClip(0, 0, 240, 240);

        return label;
    }

    /**
     * Create a label using one of the four phone-font variants (0 through 3).
     *
     * Width, height and baseline still use the common game font. Variant 0
     * is that font. Any other value draws with the current graphics font.
     */
    public static TextLabel create(String text, int fontVariant) {
        TextLabel label = new TextLabel();
        label.setText(text);
        label.setColor(0, 0, 0);
        label.fontVariant = fontVariant;

        return label;
    }

    /**
     * Draw the text with its baseline at the node y plus the common font
     * ascent.
     *
     * The foreground is clipped to the 240 by 240 pixel screen area at the
     * origin. The shadow and outline are not clipped. Afterward the
     * graphics clip is cleared and the font is the common game font again.
     */
    @Override
    protected final void draw(Graphics graphics, int parentX, int parentY) {
        switch (this.fontVariant) {
            case 0:
                graphics.setFont(Font.getFont(1879049216));
                break;
            case 1:
                graphics.setFont(Font.getFont(1879048448));
                break;
            case 2:
                graphics.setFont(Font.getFont(1879048704));
                break;
            case 3:
                graphics.setFont(Font.getFont(1879048960));
        }

        int drawX = parentX + super.x + this.alignmentOffsetX;
        int baselineY = parentY + super.y + GameCanvas.fontAscent;
        if (this.decoration == 1) {
            graphics.setColor(this.decorationColor);
            graphics.drawString(this.text, drawX + 1, baselineY + 1);
        } else if (this.decoration == 2) {
            graphics.setColor(this.decorationColor);
            graphics.drawString(this.text, drawX + 1, baselineY);
            graphics.drawString(this.text, drawX - 1, baselineY);
            graphics.drawString(this.text, drawX, baselineY + 1);
            graphics.drawString(this.text, drawX, baselineY - 1);
        }

        // Decorations are drawn before the foreground clip is applied.
        graphics.clipRect(this.clipX, this.clipY, this.clipWidth, this.clipHeight);
        graphics.setColor(this.color);
        graphics.drawString(this.text, drawX, baselineY);
        graphics.clearClip();
        graphics.setFont(GameCanvas.font);
    }

    private void setClip(int x, int y, int width, int height) {
        this.clipX = x;
        this.clipY = y;
        this.clipWidth = width;
        this.clipHeight = height;
    }

    /**
     * Set the text and measure its width using the common game font.
     *
     * The measured width stays in effect even when the label draws with
     * another font variant.
     */
    public final void setText(String text) {
        this.text = text;
        this.textWidth = GameCanvas.font.getBBoxWidth(text);
        if (this.alignment != 0) {
            this.setAlignment(this.alignment);
        }
    }

    /** Set the foreground color. The decoration color does not change. */
    public final void setColor(int red, int green, int blue) {
        this.color = Graphics.getColorOfRGB(red, green, blue);
    }

    /** Return the current text. */
    public final String getText() {
        return this.text;
    }

    @Override
    public final int getWidth() {
        return this.textWidth;
    }

    @Override
    public final int getHeight() {
        return GameCanvas.font.getHeight();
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

    /**
     * Select no decoration (0), a shadow (1) or a four-sided outline (2).
     *
     * The shadow is one pixel down and right. Both decorations use DoJa
     * color name 0. DoJa defines that name as black. Nothing changes the
     * decoration color.
     */
    public final void setDecoration(int decoration) {
        this.decoration = decoration;
    }

    /**
     * Advance the fade by changing visibility instead of alpha.
     *
     * A fade-out hides the label on its first update. A fade-in shows it
     * one update after the frame count is reached.
     */
    @Override
    protected final void updateFade(Graphics graphics) {
        if (super.fadeState != 0) {
            if (super.fadeState == 1) {
                super.visible = false;
                super.fadeState = 2;
                return;
            }

            if (super.fadeState == 2) {
                super.fadeState = 0;
                return;
            }

            if (super.fadeState == 3) {
                if (++super.fadeFrame == super.fadeFrames) {
                    super.fadeState = 4;
                    return;
                }
            } else if (super.fadeState == 4) {
                super.visible = true;
                super.fadeState = 0;
            }
        }
    }
}
