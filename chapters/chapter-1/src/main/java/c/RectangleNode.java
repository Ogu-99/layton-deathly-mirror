package c;

import com.nttdocomo.ui.Graphics;

/** A rectangle outline, solid fill or vertical RGB gradient. */
public final class RectangleNode extends DrawableNode {
    private int style;
    private int width;
    private int height;
    private int red;
    private int green;
    private int blue;
    private int endRed;
    private int endGreen;
    private int endBlue;
    private int color;

    private RectangleNode() {
    }

    /**
     * Create a rectangle with pixel dimensions and an RGBA color.
     *
     * Style 0 draws an outline. Style 1 fills it. Other values draw a
     * vertical RGB gradient from the given color to black. Gradient rows
     * ignore alpha, so a gradient does not visibly fade.
     */
    public static RectangleNode create(int width, int height, int style, int red, int green, int blue, int alpha) {
        RectangleNode rectangle = new RectangleNode();
        rectangle.setSize(width, height);
        rectangle.style = style;
        rectangle.setColor(red, green, blue, alpha);
        return rectangle;
    }

    @Override
    protected final void draw(Graphics graphics, int parentX, int parentY) {
        graphics.setColor(this.color);
        if (this.style == 0) {
            graphics.drawRect(parentX + super.x, parentY + super.y, this.width - 1, this.height - 1);
        } else if (this.style == 1) {
            graphics.fillRect(parentX + super.x, parentY + super.y, this.width, this.height);
        } else {
            parentX += super.x;
            parentY += super.y;
            int right = parentX + this.width;

            for (int row = 0; row < this.height; row++) {
                int remainingRows = this.height - row;
                int rowRed = (this.red * remainingRows + this.endRed * row) / this.height;
                int rowGreen = (this.green * remainingRows + this.endGreen * row) / this.height;
                int rowBlue = (this.blue * remainingRows + this.endBlue * row) / this.height;
                graphics.setColor(Graphics.getColorOfRGB(rowRed, rowGreen, rowBlue));
                graphics.drawLine(parentX, parentY + row, right, parentY + row);
            }
        }
    }

    @Override
    public final int getWidth() {
        return this.width;
    }

    @Override
    public final int getHeight() {
        return this.height;
    }

    /** Set the pixel dimensions. */
    public final void setSize(int width, int height) {
        this.width = width;
        this.height = height;
    }

    /** Set parent-relative position and pixel dimensions. */
    public final void setBounds(int x, int y, int width, int height) {
        this.setPosition(x, y);
        this.setSize(width, height);
    }

    /**
     * Set the outline or fill color and the gradient's starting RGB values.
     */
    public final void setColor(int red, int green, int blue, int alpha) {
        this.red = red;
        this.green = green;
        this.blue = blue;
        this.color = Graphics.getColorOfRGB(red, green, blue, alpha);
    }

    /** Advance the fade and apply the new alpha to the outline or fill. */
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

            this.setColor(this.red, this.green, this.blue, super.alpha);
        }
    }
}
