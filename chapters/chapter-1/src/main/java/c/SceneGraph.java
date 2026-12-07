package c;

import com.nttdocomo.ui.Graphics;

/**
 * The root node of the scene tree.
 *
 * The root draws a black fade curtain over its children. A separate
 * overlay node draws after the curtain.
 */
public final class SceneGraph extends DrawableNode {
    private int width;
    private int height;
    /**
     * Empty white label drawn after the curtain. Hidden until requested.
     *
     * Nothing in chapter 1 gives the label text or children. Showing it
     * draws nothing visible. Callers check {@link #showOverlayAfterFade}.
     */
    public DrawableNode overlay = null;
    /** Whether the overlay appears when the fade-out curtain completes. */
    public boolean showOverlayAfterFade;

    /** Create a root with pixel dimensions and a hidden overlay label. */
    public SceneGraph(int width, int height) {
        this.width = width;
        this.height = height;
        this.createOverlay();
        super.alpha = 255;
    }

    /**
     * Render the scene and its fade curtain, then draw the separate overlay.
     *
     * The curtain is a black rectangle over the whole root. It is drawn
     * after the children and before the overlay. It is drawn only while
     * the root has a nonzero fade state.
     */
    public final void renderFrame(Graphics graphics) {
        this.renderTree(graphics, 0, 0);
        this.overlay.renderTree(graphics, 0, 0);
    }

    @Override
    protected final void draw(Graphics graphics, int parentX, int parentY) {
    }

    @Override
    public final int getWidth() {
        return this.width;
    }

    @Override
    public final int getHeight() {
        return this.height;
    }

    /** Show the overlay when the next fade-out reaches full black. */
    public final void requestOverlayAfterFade() {
        this.showOverlayAfterFade = true;
    }

    /**
     * Show the overlay now and set the request flag.
     *
     * A fade-in update clears the flag and hides the overlay again.
     */
    public final void showOverlay() {
        this.requestOverlayAfterFade();
        this.overlay.setVisible(true);
    }

    private void createOverlay() {
        if (this.overlay == null) {
            this.overlay = TextLabel.create("", 255, 255, 255);
            this.overlay.setPosition(0, 0);
            this.overlay.setVisible(false);
        }
    }

    /**
     * Advance the black curtain and draw it over the whole root.
     *
     * Fade-out raises the curtain alpha to 255 and then stays in state 2.
     * The curtain then covers the scene until a fade-in starts. Fade-in
     * lowers the alpha to 0 and returns to state 0.
     * Every fade-in update hides the overlay and clears its request.
     */
    @Override
    protected final void updateFade(Graphics graphics) {
        if (super.fadeState != 0) {
            if (super.fadeState == 1) {
                if (++super.fadeFrame == super.fadeFrames) {
                    super.fadeState = 2;
                    if (this.showOverlayAfterFade) {
                        this.overlay.setVisible(true);
                    }
                }

                super.alpha = 255 * super.fadeFrame / super.fadeFrames;
            } else if (super.fadeState == 3) {
                if (super.fadeFrame == super.fadeFrames) {
                    super.fadeState = 0;
                    super.alpha = 0;
                } else {
                    super.alpha = 255 - 255 * super.fadeFrame / super.fadeFrames;
                    super.fadeFrame++;
                }

                this.showOverlayAfterFade = false;
                this.overlay.setVisible(false);
            }

            graphics.setColor(Graphics.getColorOfRGB(0, 0, 0, super.alpha));
            graphics.fillRect(0, 0, this.getWidth(), this.getHeight());
        }
    }
}
