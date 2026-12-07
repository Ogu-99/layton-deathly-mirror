package c;

import com.nttdocomo.ui.Graphics;

/** A line whose endpoints are stored in parent coordinates. */
public final class LineNode extends DrawableNode {
    private int endX;
    private int endY;
    private int red;
    private int green;
    private int blue;
    private int color;

    private LineNode() {
        super.x = 0;
        super.y = 0;
        this.endX = 0;
        this.endY = 0;
        this.red = 0;
        this.green = 0;
        this.blue = 0;
        this.color = 0;
    }

    /**
     * Create a line with two endpoints in the parent's pixel coordinates.
     *
     * The inherited x and y fields hold only the first endpoint. Moving the
     * node therefore moves only that endpoint.
     */
    public static LineNode create(int startX, int startY, int endX, int endY, int red, int green, int blue) {
        LineNode line = new LineNode();
        line.setColor(red, green, blue);
        line.setPosition(startX, startY);
        line.endX = endX;
        line.endY = endY;
        return line;
    }

    @Override
    protected final void draw(Graphics graphics, int parentX, int parentY) {
        graphics.setColor(this.color);
        graphics.drawLine(parentX + super.x, parentY + super.y, parentX + this.endX, parentY + this.endY);
    }

    @Override
    public final int getHeight() {
        return Math.abs(super.y - this.endY);
    }

    @Override
    public final int getWidth() {
        return Math.abs(super.x - this.endX);
    }

    private void setColor(int red, int green, int blue) {
        this.red = red;
        this.green = green;
        this.blue = blue;
        this.color = Graphics.getColorOfRGB(red, green, blue);
    }

    /** Advance the fade state. The line color stays opaque. */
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

            this.setColor(this.red, this.green, this.blue);
        }
    }
}
