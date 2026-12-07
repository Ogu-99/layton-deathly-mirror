package nazo;

import c.GameCanvas;
import c.ImageSprite;
import com.nttdocomo.ui.Image;

/**
 * The selection cursor of a button item.
 *
 * Its sprite is also the button's fourth part. The sprite has no image until
 * the group supplies one.
 */
final class ButtonCursor {
    final ImageSprite sprite;
    private final int flipMode;
    private final int x;
    private final int y;
    private int frame;

    /** Create a visible cursor sprite with the layout's flip mode. */
    ButtonCursor(ButtonLayout layout) {
        sprite = ImageSprite.create(null);
        flipMode = layout.cursorFlipMode();
        x = layout.cursorX();
        y = layout.cursorY();
        sprite.setFlipMode(flipMode);
        sprite.setVisible(true);
    }

    /** Show the cursor and advance its pulse around the layout position. */
    void animate() {
        sprite.setVisible(true);
        GameCanvas.animateCursor(sprite, x, y, frame++);
    }

    void hide() {
        sprite.setVisible(false);
    }

    /** Set the cursor image unless the flip mode and position are all -1. */
    void setImage(Image image) {
        if (flipMode != -1 || x != -1 || y != -1) {
            sprite.setImage(image);
        }
    }

    /** Detach the sprite's children and drop its image references. */
    void release() {
        sprite.clearChildren();
        sprite.release();
    }
}
