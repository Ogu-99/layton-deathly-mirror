package nazo;

import c.DrawableNode;
import c.GameCanvas;
import c.ImageSprite;
import c.SceneGraph;
import com.nttdocomo.ui.Dialog;
import com.nttdocomo.ui.Image;

/**
 * A group of puzzle items of one kind under a shared container sprite.
 *
 * Groups hold the puzzle-screen buttons, the judgment animations and image
 * pages. The original {@code toString} and debug dialogs name this class
 * {@code oObjectItem}. Call {@link #init} before adding items and
 * {@link #release} before initializing the group again.
 */
public final class PuzzleItemGroup {
    /** Timed animation frames. Only the current frame is visible. */
    public static final int KIND_ANIMATION = 2;
    /** Buttons with a highlighted state and a selection cursor. */
    public static final int KIND_BUTTONS = 3;
    /** Image pages. Only the current page is visible. */
    public static final int KIND_IMAGE_PAGES = 4;

    /** Maximum number of items that one group can hold. */
    private static final int CAPACITY = 255;

    /** Graph passed to the most recent {@link #init} call of any group. */
    private static SceneGraph sceneGraph = null;

    /** Items in insertion order. Unused slots up to the capacity are null. */
    PuzzleItem[] items;
    private int[] skippedIndices;
    /** Current frame, highlighted button or page. -1 highlights no button. */
    public int currentIndex;
    /** Container that parents every item. Its image is the group background. */
    public ImageSprite container = null;
    /** 1 shifts a chosen button one pixel right and down. */
    int chosenButtonShift;
    /** Group kind such as {@link #KIND_BUTTONS}. Zero after release. */
    public int kind = 0;
    private String label = "null";
    public int itemCount;

    /** Detach the container, release every item and allow a new init. */
    public void release() {
        if (items != null) {
            container.clearChildren();
            sceneGraph.removeChild(container);

            for (int item = 0; item < itemCount; item++) {
                if (items[item] != null) {
                    items[item].release();
                    items[item] = null;
                }
            }

            itemCount = 0;
            items = null;
            kind = 0;
        }

        container = null;
        skippedIndices = null;
    }

    /**
     * Prepare an empty group and create its container from a background.
     *
     * The label only appears in debug dialogs. A group that was not released
     * shows an error dialog and is then released before reuse.
     */
    public void init(SceneGraph graph, String label, int kind, Image background) {
        if (this.kind != 0) {
            // "Not released." The text adds both kinds and the old label.
            Dialog dialog = new Dialog(2, "oObjectItem initial");
            String kinds = "now obj = " + this.kind + "+\nnew obj = " + kind;
            dialog.setText("解放されていません。\n" + kinds + "\n" + this.label);
            dialog.show();
            release();
        }

        sceneGraph = graph;
        this.label = label;
        itemCount = 0;
        items = new PuzzleItem[CAPACITY];
        currentIndex = 0;
        this.kind = kind;
        container = ImageSprite.create(background);
    }

    /** Return to the first item, hide the container and reset every item. */
    public void reset() {
        currentIndex = 0;
        hide();

        for (int item = 0; item < itemCount; item++) {
            if (items[item] != null) {
                items[item].reset();
            }
        }
    }

    /**
     * Update every item for one game update.
     *
     * Animation groups advance past finished frames and skipped indices.
     * They wrap to the first frame only when the index lands exactly on the
     * item count. A later item can start in the same update.
     *
     * @return true when a held animation frame has finished
     */
    public boolean update() {
        for (int item = 0; item < itemCount; item++) {
            if (items[item] == null) {
                continue;
            }

            int result = items[item].update(currentIndex);
            if (result == PuzzleItem.FRAME_RUNNING || kind != KIND_ANIMATION) {
                continue;
            }

            if (result == PuzzleItem.ANIMATION_FINISHED) {
                return true;
            }

            if (result == PuzzleItem.FRAME_FINISHED) {
                do {
                    currentIndex++;
                } while (isSkipped(currentIndex));

                if (currentIndex == itemCount) {
                    currentIndex = 0;
                }
            }
        }

        return false;
    }

    private boolean isSkipped(int index) {
        if (skippedIndices != null) {
            for (int skipped = 0; skipped < skippedIndices.length; skipped++) {
                if (skippedIndices[skipped] == index) {
                    return true;
                }
            }
        }

        return false;
    }

    /** Set the animation frame indices to pass over. The array is kept. */
    public void setSkippedIndices(int[] indices) {
        skippedIndices = indices;
    }

    public PuzzleItem itemAt(int index) {
        return items[index];
    }

    /** Return the last button with this result, or null if none matches. */
    public PuzzleItem findItem(String result) {
        PuzzleItem found = null;

        for (int item = 0; item < itemCount; item++) {
            if (items[item].result.equals(result)) {
                found = items[item];
            }
        }

        return found;
    }

    /** Give every button cursor an image. Null leaves the cursors blank. */
    public void setCursorImage(Image image) {
        for (int item = 0; item < itemCount; item++) {
            items[item].setCursorImage(image);
        }
    }

    /** Hide every button cursor. Only button groups have cursors. */
    public void hideCursors() {
        for (int item = 0; item < itemCount; item++) {
            items[item].hideCursor();
        }
    }

    private void addItem(PuzzleItem item) {
        items[itemCount] = item;
        itemCount++;
    }

    /**
     * Add the items to the container and the container to a graph.
     *
     * Items are added in reverse order. The first item therefore draws last.
     */
    public void attach(SceneGraph graph, int x, int y) {
        for (int item = itemCount - 1; item >= 0; item--) {
            container.addChild(items[item]);
        }

        graph.addChildAt(container, x, y);
    }

    /** Move the current item in front of the other items. */
    public void bringCurrentToFront() {
        container.addChild(items[currentIndex]);
    }

    /** Show the container as the front child of the latest init's graph. */
    public void show() {
        container.setVisible(true);
        sceneGraph.addChild(container);
    }

    public void hide() {
        container.setVisible(false);
    }

    /**
     * Add one frame to an animation group.
     *
     * The duration counts game updates. A duration of -1 holds the frame
     * until the fade settles and then ends the animation. Fade modes 0 to 2
     * also make the graph from the latest init of any group the fade timer
     * for every animation item.
     */
    public void addAnimationFrame(Image image, int frameDuration, int fadeMode, int x, int y) {
        if (kind != KIND_ANIMATION) {
            // "Something other than a button was set." The text is reused
            // from the button check although this call adds a frame.
            Dialog dialog = new Dialog(2, "oObjectItem addAnime");
            dialog.setText("ボタン以外がセットされました\n" + label);
            dialog.show();
            return;
        }

        PuzzleItem frame = PuzzleItem.createAnimationFrame(itemCount, image, frameDuration, fadeMode, x, y);
        frame.setVisible(true);
        if ((fadeMode == 0 || fadeMode == 1 || fadeMode == 2) && sceneGraph != null) {
            PuzzleItem.setFadeGraph(sceneGraph);
        }

        addItem(frame);
    }

    /**
     * Add one page per image at the same position.
     *
     * The page index becomes its row when axis is 0 and its column otherwise.
     */
    public void addImagePages(Image[] images, int x, int y, int axis) {
        for (int image = 0; image < images.length; image++) {
            int position = itemCount;
            PuzzleItem page = PuzzleItem.createImagePage(itemCount, images[image], x, y);
            if (axis == 0) {
                page.row = position;
            } else {
                page.column = position;
            }

            page.setVisible(true);
            addItem(page);
        }
    }

    /**
     * Add an item of the group's kind that draws existing nodes. Each node
     * shifts by x and y. Only animation groups use duration and fade mode.
     */
    public void addParts(DrawableNode[] parts, int frameDuration, int fadeMode, int x, int y) {
        PuzzleItem item = PuzzleItem.createFromParts(parts, itemCount, kind, frameDuration, fadeMode, x, y);
        addItem(item);
    }

    /**
     * Add a button made from normal, highlighted and chosen images.
     *
     * Any exception is ignored. A full group therefore drops the button.
     */
    void addButton(Image[] images, int imageX, int imageY, ButtonLayout layout) {
        try {
            if (kind != KIND_BUTTONS) {
                showNotButtonGroupDialog();
                return;
            }

            PuzzleItem button = PuzzleItem.createButton(itemCount, images, imageX, imageY, layout);
            button.setVisible(true);
            addItem(button);
        } catch (Exception failure) {
            // The original discards every failure here.
        }
    }

    /**
     * Add a button made from normal, highlighted and chosen sprites.
     *
     * The sprites keep their own positions. The two image offsets are not
     * used.
     */
    public void addSpriteButton(
        ImageSprite normalSprite,
        ImageSprite highlightedSprite,
        ImageSprite chosenSprite,
        int unusedImageX,
        int unusedImageY,
        int cursorFlipMode,
        int cursorX,
        int cursorY,
        int column,
        int row,
        String result
    ) {
        if (kind != KIND_BUTTONS) {
            showNotButtonGroupDialog();
            return;
        }

        ImageSprite[] sprites = new ImageSprite[]{normalSprite, highlightedSprite, chosenSprite};
        ButtonLayout layout = new ButtonLayout(cursorFlipMode, cursorX, cursorY, column, row, result);
        PuzzleItem button = PuzzleItem.createButtonFromSprites(itemCount, sprites, layout);
        button.setVisible(true);
        addItem(button);
    }

    private void showNotButtonGroupDialog() {
        // "Something other than a button was set."
        Dialog dialog = new Dialog(2, "oObjectItem addButton");
        dialog.setText("ボタン以外がセットされました\n" + label);
        dialog.show();
    }

    /**
     * Choose every highlighted or chosen button.
     *
     * A chosen button moves one pixel right and down if the group enables it.
     *
     * @return the result of the last such button, or an empty string
     */
    public String chooseHighlighted() {
        return ItemSelection.chooseHighlighted(this);
    }

    /** Reset the buttons with this result and then update the group. */
    public void resetButtons(String result) {
        if (kind != KIND_BUTTONS) {
            return;
        }

        for (int item = 0; item < itemCount; item++) {
            if (items[item].result.equals(result)) {
                items[item].reset();
            }
        }

        update();
    }

    /**
     * Make the next item toward the latest direction key current. The search
     * wraps at edges and the next {@link #update} shows the highlight. Return
     * false if nothing is highlighted or no visible item was reached.
     */
    public boolean moveSelectionWithWrap(GameCanvas canvas) {
        return ItemSelection.move(this, canvas, true);
    }

    /**
     * Make the next item toward the latest direction key current. Only image
     * pages wrap at edges. The next {@link #update} shows the highlight.
     * Return false if nothing is highlighted or no visible item was reached.
     */
    public boolean moveSelection(GameCanvas canvas) {
        return ItemSelection.move(this, canvas, kind == KIND_IMAGE_PAGES);
    }

    /**
     * Make a visible item current when its number-key shortcut was pressed.
     * Keys 1, 2, 4 and 5 match items whose column plus twice the row is 0,
     * 1, 2 or 3. A visible item with another sum throws.
     *
     * @return the result of the last matching item, or an empty string
     */
    public String selectByShortcut(int pressedKeys) {
        return ItemSelection.selectByShortcut(this, pressedKeys);
    }

    @Override
    public String toString() {
        return "oObjectItem";
    }
}
