package nazo;

import c.DrawableNode;
import c.ImageSprite;
import c.SceneGraph;
import com.nttdocomo.ui.Graphics;
import com.nttdocomo.ui.Image;

/**
 * One element of a {@link PuzzleItemGroup}.
 *
 * An item is an animation frame, a button or an image page. Its kind matches
 * the group kinds. A button has four parts: the normal, highlighted and
 * chosen images and a cursor sprite. Other kinds show or hide all their
 * parts together.
 */
public final class PuzzleItem extends DrawableNode {
    /** A button that is neither highlighted nor chosen. */
    static final int BUTTON_NORMAL = 0;
    /** The button under the cursor. */
    static final int BUTTON_HIGHLIGHTED = 1;
    /** A button that the player confirmed. */
    static final int BUTTON_CHOSEN = 2;

    /** Frame duration that holds the frame until the screen fade settles. */
    private static final int HOLD_UNTIL_FADE = -1;
    /** State of a shown held frame that waits for the fade to settle. */
    private static final int WAITING_FOR_FADE = -2;
    /** Fade mode without a fade. Only a held frame waits for one to settle. */
    private static final int NO_FADE = -1;

    /** Update result: the frame has not finished. */
    static final int FRAME_RUNNING = 0;
    /** Update result: the group should advance to its next frame. */
    static final int FRAME_FINISHED = 1;
    /** Update result: a held frame has finished the whole animation. */
    static final int ANIMATION_FINISHED = 2;

    /**
     * Graph whose fade times animation frames. Items created from parts rely
     * on a graph set when an earlier frame was added.
     */
    private static SceneGraph fadeGraph = null;

    private int index;
    /**
     * Drawable parts. Buttons store normal, highlighted, chosen and cursor
     * sprites in that order. Animation frames and pages draw every part.
     */
    public DrawableNode[] parts;
    /** Selection cursor of a button. Null for other kinds and after release. */
    private ButtonCursor cursor;
    /** Menu column and row for direction keys and number-key shortcuts. */
    int column;
    int row;
    /** Button result such as "hint". Null for other kinds and after release. */
    String result;
    private int initialState;
    /** Draw offset. A chosen button can move one pixel right and down. */
    int pressOffsetX;
    int pressOffsetY;
    /** Button state, remaining frame updates or 1 for a shown image page. */
    public int state;
    private int frameDuration;
    /**
     * Screen fade around an animation frame. 0 fades out at the end, 1 fades
     * in at the start and 2 does both. -1 advances without waiting.
     */
    private int fadeMode;
    private int kind;

    static void setFadeGraph(SceneGraph graph) {
        fadeGraph = graph;
    }

    private void setInitialState(int value) {
        initialState = value;
        state = value;
    }

    /**
     * Hide every part and restore the initial state. Buttons show their
     * normal image again.
     */
    void reset() {
        pressOffsetX = 0;
        pressOffsetY = 0;

        // The original restores the state inside the loop. An item without
        // parts keeps its current state.
        for (int part = 0; part < parts.length; part++) {
            state = initialState;
            parts[part].setVisible(false);
        }

        if (kind == PuzzleItemGroup.KIND_BUTTONS) {
            parts[0].setVisible(true);
        }
    }

    /**
     * Advance this item for one game update and return a {@code FRAME_} or
     * {@code ANIMATION_} result. A highlighted button also returns
     * {@code FRAME_FINISHED}. Groups only act on animation-frame results.
     */
    int update(int currentIndex) {
        switch (kind) {
            case PuzzleItemGroup.KIND_ANIMATION:
                return updateAnimationFrame(currentIndex);
            case PuzzleItemGroup.KIND_BUTTONS:
                return updateButton(currentIndex);
            case PuzzleItemGroup.KIND_IMAGE_PAGES:
                updateImagePage(currentIndex);
                return FRAME_RUNNING;
            default:
                return FRAME_RUNNING;
        }
    }

    private int updateAnimationFrame(int currentIndex) {
        if (index != currentIndex) {
            setPartsVisible(false);
            state = frameDuration;
            return FRAME_RUNNING;
        }

        if (state == HOLD_UNTIL_FADE) {
            setPartsVisible(true);
            state = WAITING_FOR_FADE;
            if (fadeMode == 1 || fadeMode == 2) {
                fadeGraph.startFade(1);
            }
            return FRAME_RUNNING;
        }

        if (state == WAITING_FOR_FADE) {
            return isFadeSettled() ? ANIMATION_FINISHED : FRAME_RUNNING;
        }

        if (state == frameDuration) {
            setPartsVisible(true);
            if (fadeMode == 1 || fadeMode == 2) {
                fadeGraph.startFade(1);
            }
        }

        if (state > 0) {
            if (state == 1 && (fadeMode == 0 || fadeMode == 2)) {
                fadeGraph.startFade(0);
            }

            state--;
            return FRAME_RUNNING;
        }

        if (state != 0) {
            return FRAME_RUNNING;
        }

        if (fadeMode == NO_FADE) {
            state = frameDuration;
            setPartsVisible(false);
            return FRAME_FINISHED;
        }

        if (isFadeSettled()) {
            state = frameDuration;
            reset();
            return FRAME_FINISHED;
        }

        return FRAME_RUNNING;
    }

    /** Return whether the fade graph is idle or has finished fading out. */
    private static boolean isFadeSettled() {
        return fadeGraph.fadeState == 2 || fadeGraph.fadeState == 0;
    }

    private int updateButton(int currentIndex) {
        if (state == BUTTON_CHOSEN) {
            parts[BUTTON_HIGHLIGHTED].setVisible(false);
            parts[BUTTON_CHOSEN].setVisible(true);
            return FRAME_RUNNING;
        }

        if (index == currentIndex) {
            parts[state].setVisible(false);
            state = BUTTON_HIGHLIGHTED;
            parts[state].setVisible(true);
            cursor.animate();
            return FRAME_FINISHED;
        }

        if (state == BUTTON_HIGHLIGHTED) {
            parts[state].setVisible(false);
            cursor.hide();
            state = BUTTON_NORMAL;
            parts[state].setVisible(true);
        }

        return FRAME_RUNNING;
    }

    private void updateImagePage(int currentIndex) {
        setPartsVisible(index == currentIndex);
        state = index == currentIndex ? 1 : 0;
    }

    private void setPartsVisible(boolean visible) {
        for (int part = 0; part < parts.length; part++) {
            parts[part].setVisible(visible);
        }
    }

    private PuzzleItem() {
    }

    /** Create an image page drawn at a position relative to its group. */
    static PuzzleItem createImagePage(int index, Image image, int x, int y) {
        PuzzleItem item = new PuzzleItem();
        item.parts = new ImageSprite[1];
        item.parts[0] = ImageSprite.create(image);
        item.addChild(item.parts[0]);
        item.index = index;
        item.kind = PuzzleItemGroup.KIND_IMAGE_PAGES;
        item.setPosition(x, y);
        return item;
    }

    /**
     * Create an item from existing parts and shift each part by x and y.
     *
     * The item also moves to x and y until its first draw. Only animation
     * items use the duration and fade mode.
     */
    static PuzzleItem createFromParts(
        DrawableNode[] parts,
        int index,
        int kind,
        int frameDuration,
        int fadeMode,
        int x,
        int y
    ) {
        PuzzleItem item = new PuzzleItem();
        item.parts = parts;
        for (int part = 0; part < item.parts.length; part++) {
            item.parts[part].x += x;
            item.parts[part].y += y;
            item.addChild(item.parts[part]);
        }

        item.index = index;
        item.kind = kind;
        if (item.kind == PuzzleItemGroup.KIND_ANIMATION) {
            item.setInitialState(frameDuration);
            item.fadeMode = fadeMode;
            item.frameDuration = item.state;
        }

        item.setPosition(x, y);
        item.reset();
        return item;
    }

    /**
     * Create a hidden animation frame. The duration counts game updates.
     * -1 holds the frame until the fade graph settles and ends the animation.
     */
    static PuzzleItem createAnimationFrame(int index, Image image, int frameDuration, int fadeMode, int x, int y) {
        PuzzleItem item = new PuzzleItem();
        item.setInitialState(frameDuration);
        item.frameDuration = item.state;
        ImageSprite frame = ImageSprite.create(image);
        item.parts = new ImageSprite[1];
        item.parts[0] = frame;
        frame.setPosition(x, y);
        item.addChild(frame);
        frame.setVisible(false);
        item.index = index;
        item.kind = PuzzleItemGroup.KIND_ANIMATION;
        item.fadeMode = fadeMode;
        item.reset();
        return item;
    }

    /** Create a button from three images placed at imageX and imageY. */
    static PuzzleItem createButton(int index, Image[] images, int imageX, int imageY, ButtonLayout layout) {
        PuzzleItem item = new PuzzleItem();
        item.setInitialState(0);
        item.parts = new ImageSprite[4];
        item.parts[0] = ImageSprite.create(images[0]);
        item.addChildAt(item.parts[0], imageX, imageY);
        item.parts[0].setVisible(true);
        item.parts[1] = ImageSprite.create(images[1]);
        item.addChildAt(item.parts[1], imageX, imageY);
        item.parts[1].setVisible(false);
        item.parts[2] = ImageSprite.create(images[2]);
        item.addChildAt(item.parts[2], imageX, imageY);
        item.parts[2].setVisible(false);
        item.finishButton(index, layout);
        return item;
    }

    /** Create a button from normal, highlighted and chosen sprites. */
    static PuzzleItem createButtonFromSprites(int index, ImageSprite[] sprites, ButtonLayout layout) {
        PuzzleItem item = new PuzzleItem();
        item.setInitialState(0);
        item.parts = new ImageSprite[4];
        for (int part = 0; part < 3; part++) {
            item.parts[part] = sprites[part];
            item.addChild(sprites[part]);
            sprites[part].setVisible(part == 0);
        }

        item.finishButton(index, layout);
        return item;
    }

    /** Add the cursor as the fourth part, store the layout and reset. */
    private void finishButton(int index, ButtonLayout layout) {
        cursor = new ButtonCursor(layout);
        parts[3] = cursor.sprite;
        addChildAt(cursor.sprite, layout.cursorX(), layout.cursorY());
        this.index = index;
        kind = PuzzleItemGroup.KIND_BUTTONS;
        column = layout.column();
        row = layout.row();
        result = layout.result();
        reset();
    }

    /** Detach the parts and drop references. Images stay with the archive. */
    void release() {
        if (parts != null) {
            for (int part = 0; part < parts.length; part++) {
                if (parts[part] != null) {
                    // Only sprite parts lose their children. The original
                    // skipped other parts through a failed cast.
                    if (parts[part] instanceof ImageSprite) {
                        parts[part].clearChildren();
                    }

                    parts[part] = null;
                }
            }

            parts = null;
        }

        if (cursor != null) {
            cursor.release();
            cursor = null;
        }

        state = 0;
        index = 0;
        result = null;
    }

    /** Give a button's cursor an image. Other kinds throw an exception. */
    void setCursorImage(Image image) {
        cursor.setImage(image);
    }

    /** Hide a button's cursor. Other kinds throw an exception. */
    void hideCursor() {
        cursor.hide();
    }

    /**
     * Move every kind except image pages to its press offset.
     *
     * The parts carry the layout position. This draw moves the item's own
     * origin back to zero. A shifted chosen button sits one pixel lower right.
     */
    @Override
    protected void draw(Graphics graphics, int parentX, int parentY) {
        if (kind != PuzzleItemGroup.KIND_IMAGE_PAGES) {
            setPosition(pressOffsetX, pressOffsetY);
        }
    }

    @Override
    public int getWidth() {
        return parts[0].getWidth();
    }

    @Override
    public int getHeight() {
        return parts[0].getHeight();
    }

    /** Items do not fade. Their parts and the scene graph handle fades. */
    @Override
    protected void updateFade(Graphics graphics) {
    }
}
