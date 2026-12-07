package scene;

import c.DrawableNode;
import c.GameCanvas;
import c.ImageSprite;
import c.ResourceArchive;
import c.SceneGraph;

/**
 * The drawing nodes of {@link BagMenuScene} and their visual states.
 *
 * Each item icon has three frames: normal, highlighted and pressed. A
 * pressed icon or button moves two pixels right and down. The view is
 * rebuilt on every entry and released when the scene leaves.
 */
final class BagMenuView {
    private static final int NORMAL = 0;
    private static final int HIGHLIGHTED = 1;
    private static final int PRESSED = 2;

    /** Image names per item for the normal, highlighted and pressed frames. */
    private static final String[][] ITEM_IMAGES = new String[][]{
        {"i_bag_suiri0.gif", "i_bag_suiri1.gif", "i_bag_suiri2.gif"},
        {"i_bag_mono0.gif", "i_bag_mono1.gif", "i_bag_mono2.gif"},
        {"i_bag80.gif", "i_bag81.gif", "i_bag82.gif"},
        {"i_bag40.gif", "i_bag41.gif", "i_bag42.gif"}
    };
    /** Bag pixel positions of the memo, storeroom, options and save icons. */
    private static final int[][] ITEM_POSITIONS = new int[][]{{11, 40}, {70, 82}, {125, 40}, {175, 75}};
    /** The pixel x of the title button and its highlight when not pressed. */
    private static final int TITLE_BUTTON_X = 214;

    private DrawableNode bag;
    /** The "?" icon that replaces the storeroom while it is locked. */
    private DrawableNode lockedStoreroom;
    /** Item icons indexed by item and then by frame. */
    private final DrawableNode[][] itemIcons = new DrawableNode[BagMenuScene.ITEM_COUNT][3];
    /** Storeroom frames from i_bag_mono4..6 that replace the usual icon. */
    private final DrawableNode[] alternateStoreroom = new DrawableNode[3];
    private DrawableNode itemCursor;
    private DrawableNode closeCursor;
    private ImageSprite closeLabel;
    private ImageSprite closeHighlight;
    private DrawableNode titleButton;
    private DrawableNode titleButtonHighlight;
    private DrawableNode titleCursor;
    private DrawableNode newMemoMarker;
    private DrawableNode newStoreroomMarker;
    private TitleReturnDialog titleDialog;

    /** Return a new copy of the resource batch that {@link #build} reads. */
    static String[] resourceNames() {
        return new String[]{
            "bag.gif",
            "i_bag_mono3.gif",
            "i_bag_suiri0.gif",
            "i_bag_suiri1.gif",
            "i_bag_suiri2.gif",
            "i_bag_mono0.gif",
            "i_bag_mono1.gif",
            "i_bag_mono2.gif",
            "i_bag80.gif",
            "i_bag81.gif",
            "i_bag82.gif",
            "i_bag40.gif",
            "i_bag41.gif",
            "i_bag42.gif",
            "i_bag_mono4.gif",
            "i_bag_mono5.gif",
            "i_bag_mono6.gif",
            "new_spr.gif",
            "i_bag_close.gif",
            "i_bag_return.gif"
        };
    }

    /**
     * Create the nodes from the loaded batch and add the bag to the graph.
     *
     * The order of the additions is the drawing order.
     *
     * @param alternateIcons true to show i_bag_mono4..6 for the storeroom
     */
    void build(GameCanvas canvas, SceneGraph graph, ResourceArchive resources, boolean alternateIcons) {
        bag = ImageSprite.create(resources.image("bag.gif"));
        lockedStoreroom = ImageSprite.create(resources.image("i_bag_mono3.gif"));
        for (int item = 0; item < BagMenuScene.ITEM_COUNT; item++) {
            for (int frame = NORMAL; frame <= PRESSED; frame++) {
                itemIcons[item][frame] = ImageSprite.create(resources.image(ITEM_IMAGES[item][frame]));
            }
        }

        for (int frame = NORMAL; frame <= PRESSED; frame++) {
            alternateStoreroom[frame] = ImageSprite.create(resources.image("i_bag_mono" + (4 + frame) + ".gif"));
        }

        graph.addChildAt(bag, (240 - bag.getWidth()) / 2, 0);
        addItemIcons(alternateIcons);
        addCursors();
        addStatusMarkers(canvas, resources);
        addCloseButton(resources);
        addTitleButton(resources);
        titleDialog = TitleReturnDialog.create(bag, (ImageSprite) itemCursor);
    }

    private void addItemIcons(boolean alternateIcons) {
        // All normal frames come first, then the highlighted and pressed ones.
        for (int frame = NORMAL; frame <= PRESSED; frame++) {
            for (int item = 0; item < BagMenuScene.ITEM_COUNT; item++) {
                bag.addChildAt(itemIcons[item][frame], ITEM_POSITIONS[item][0], ITEM_POSITIONS[item][1]);
                if (frame > NORMAL) {
                    itemIcons[item][frame].setVisible(false);
                }
            }
        }

        int[] storeroomPosition = ITEM_POSITIONS[BagMenuScene.ITEM_STOREROOM];
        for (int frame = NORMAL; frame <= PRESSED; frame++) {
            bag.addChildAt(alternateStoreroom[frame], storeroomPosition[0], storeroomPosition[1]);
        }

        if (alternateIcons) {
            itemIcons[BagMenuScene.ITEM_STOREROOM][HIGHLIGHTED].setVisible(false);
            alternateStoreroom[HIGHLIGHTED].setVisible(false);
            alternateStoreroom[PRESSED].setVisible(false);
        } else {
            for (DrawableNode icon : alternateStoreroom) {
                icon.setVisible(false);
            }
        }
    }

    private void addCursors() {
        ImageSprite pointer = ImageSprite.create(GameCanvas.commonResources.image("i_cur.gif"));
        ImageSprite closePointer = ImageSprite.copyImagePlacement(pointer);
        itemCursor = pointer;
        closeCursor = closePointer;
        bag.addChildAt(itemCursor, bag.getWidth() / 2, 0);
        bag.addChildAt(closeCursor, 164, 164);
        pointer.setFlipMode(3);
        closePointer.setFlipMode(5);
    }

    /**
     * Show the locked storeroom icon and the "NEW" markers.
     *
     * The storeroom status comes from
     * {@code StoreroomProgress.getMenuState}. Status 0 shows the locked icon.
     * Status 1 adds a marker at the storeroom. Status 3 hides the usual
     * storeroom icon. Story flag 100 adds a marker at the memos. The memo
     * list clears that flag when it returns to the bag.
     */
    private void addStatusMarkers(GameCanvas canvas, ResourceArchive resources) {
        int[] storeroomPosition = ITEM_POSITIONS[BagMenuScene.ITEM_STOREROOM];
        DrawableNode storeroomIcon = itemIcons[BagMenuScene.ITEM_STOREROOM][NORMAL];
        if (canvas.saveData.getStoreroom().getMenuState() == 0) {
            bag.addChildAt(lockedStoreroom, storeroomPosition[0], storeroomPosition[1]);
            storeroomIcon.setVisible(false);
        }

        if (canvas.saveData.getStoreroom().getMenuState() == 3) {
            storeroomIcon.setVisible(false);
        }

        // new_spr.gif is a strip of four 30 by 10 pixel "NEW!" frames.
        ImageSprite memoMarker = ImageSprite.create(resources.image("new_spr.gif"));
        ImageSprite storeroomMarker = ImageSprite.create(resources.image("new_spr.gif"));
        memoMarker.startSheetAnimation(0, 0, 30, 10);
        storeroomMarker.startSheetAnimation(0, 0, 30, 10);
        newMemoMarker = memoMarker;
        newStoreroomMarker = storeroomMarker;
        if (canvas.gameState.hasStoryFlag(100)) {
            bag.addChildAt(newMemoMarker, 40, 60);
        }

        if (canvas.saveData.getStoreroom().getMenuState() == 1) {
            bag.addChildAt(newStoreroomMarker, 100, 100);
        }
    }

    private void addCloseButton(ResourceArchive resources) {
        // i_bag_close.gif has four 54-pixel cells: the label, its highlight
        // and pressed versions of both. The highlight draws behind the label.
        closeLabel = ImageSprite.create(resources.image("i_bag_close.gif"));
        closeHighlight = ImageSprite.copyImagePlacement(closeLabel);
        bag.addChildAt(closeHighlight, 173, 154);
        bag.addChildAt(closeLabel, 173, 154);
        closeHighlight.setSourceRegion(54, 0, 54, 31);
        closeLabel.setSourceRegion(0, 0, 54, 31);
    }

    private void addTitleButton(ResourceArchive resources) {
        ImageSprite pointer = ImageSprite.copyImagePlacement((ImageSprite) itemCursor);
        titleCursor = pointer;
        bag.addChildAt(titleCursor, 203, 8);
        pointer.setFlipMode(5);
        titleCursor.setVisible(false);

        // i_bag_return.gif holds the 24-pixel button with its highlight frame
        // to the right. The highlight draws over the button.
        ImageSprite button = ImageSprite.create(resources.image("i_bag_return.gif"));
        ImageSprite highlight = ImageSprite.copyImagePlacement(button);
        titleButton = button;
        titleButtonHighlight = highlight;
        bag.addChildAt(titleButton, TITLE_BUTTON_X, 2);
        bag.addChildAt(titleButtonHighlight, TITLE_BUTTON_X, 2);
        button.setSourceRegion(0, 0, 24, 24);
        highlight.setSourceRegion(24, 0, 24, 24);
        titleButtonHighlight.setVisible(false);
    }

    TitleReturnDialog titleDialog() {
        return titleDialog;
    }

    /** Return 0 for the title button at rest or 2 while it is pressed. */
    int titleButtonOffset() {
        return titleButtonHighlight.x - TITLE_BUTTON_X;
    }

    /** Move the title button and its highlight by the same pixel offset. */
    void shiftTitleButton(int offset) {
        titleButtonHighlight.setPosition(titleButtonHighlight.x + offset, titleButtonHighlight.y + offset);
        titleButton.setPosition(titleButton.x + offset, titleButton.y + offset);
    }

    /**
     * Show the selected item or close button and place the cursor.
     *
     * @param selection an item index or {@link BagMenuScene#CLOSE}
     * @param pressed true to show the selection pressed instead of highlighted
     */
    void showSelection(int selection, boolean pressed) {
        hideItemHighlights();
        closeHighlight.setVisible(false);
        if (!pressed) {
            if (selection < BagMenuScene.CLOSE) {
                itemIcons[selection][HIGHLIGHTED].setVisible(true);
            } else {
                closeHighlight.setVisible(true);
            }
        } else if (selection < BagMenuScene.CLOSE) {
            itemIcons[selection][NORMAL].setVisible(false);
            DrawableNode pressedIcon = itemIcons[selection][PRESSED];
            pressedIcon.setVisible(true);
            pressedIcon.setPosition(pressedIcon.x + 2, pressedIcon.y + 2);
        } else {
            closeHighlight.setVisible(true);
            closeLabel.setPosition(closeLabel.x + 2, closeLabel.y + 2);
            closeHighlight.setPosition(closeHighlight.x + 2, closeHighlight.y + 2);
            closeLabel.setSourceRegion(108, 0, 54, 31);
            closeHighlight.setSourceRegion(162, 0, 54, 31);
        }

        if (selection == BagMenuScene.CLOSE) {
            itemCursor.setVisible(false);
            closeCursor.setVisible(true);
        } else {
            closeCursor.setVisible(false);
            itemCursor.setVisible(true);
            int cursorX = ITEM_POSITIONS[selection][0] + 15;
            int cursorY = ITEM_POSITIONS[selection][1] - itemCursor.getHeight() - 3;
            itemCursor.setPosition(cursorX, cursorY);
        }
    }

    private void hideItemHighlights() {
        for (int item = 0; item < BagMenuScene.ITEM_COUNT; item++) {
            itemIcons[item][HIGHLIGHTED].setVisible(false);
        }
    }

    /**
     * Show the alternate storeroom icon for the current selection.
     *
     * The usual storeroom frames are hidden. A selected storeroom shows the
     * highlighted alternate frame. When pressed it shows the pressed frame
     * in place of the normal one.
     */
    void showAlternateStoreroom(int selection, boolean titleButtonFocused, boolean pressed) {
        DrawableNode[] usualFrames = itemIcons[BagMenuScene.ITEM_STOREROOM];
        usualFrames[NORMAL].setVisible(false);
        usualFrames[HIGHLIGHTED].setVisible(false);
        usualFrames[PRESSED].setVisible(false);
        alternateStoreroom[HIGHLIGHTED].setVisible(false);
        if (selection != BagMenuScene.ITEM_STOREROOM || titleButtonFocused) {
            return;
        }

        if (!pressed) {
            alternateStoreroom[HIGHLIGHTED].setVisible(true);
            return;
        }

        DrawableNode pressedIcon = alternateStoreroom[PRESSED];
        alternateStoreroom[NORMAL].setVisible(false);
        pressedIcon.setVisible(true);
        pressedIcon.setPosition(pressedIcon.x + 2, pressedIcon.y + 2);
    }

    /** Move the visible focus between the items and the title button. */
    void showTitleButtonFocus(boolean focused) {
        if (!focused) {
            titleCursor.setVisible(false);
            titleButtonHighlight.setVisible(false);
            return;
        }

        hideItemHighlights();
        itemCursor.setVisible(false);
        titleCursor.setVisible(true);
        titleButtonHighlight.setVisible(true);
    }

    /** Detach every node and remove the bag from the scene graph. */
    void release(SceneGraph graph) {
        detach(newStoreroomMarker);
        detach(newMemoMarker);
        if (bag != null) {
            graph.removeChild(bag);
        }

        detach(closeHighlight);
        detach(closeLabel);
        detach(closeCursor);
        detach(itemCursor);
        for (int frame = PRESSED; frame >= NORMAL; frame--) {
            detach(alternateStoreroom[frame]);
            alternateStoreroom[frame] = null;
        }

        for (int item = BagMenuScene.ITEM_COUNT - 1; item >= 0; item--) {
            for (int frame = PRESSED; frame >= NORMAL; frame--) {
                detach(itemIcons[item][frame]);
                itemIcons[item][frame] = null;
            }
        }

        detach(lockedStoreroom);
        detach(bag);
        detach(titleCursor);
        detach(titleButtonHighlight);
        detach(titleButton);
        if (titleDialog != null) {
            titleDialog.release();
        }

        clearReferences();
    }

    private void clearReferences() {
        newStoreroomMarker = null;
        newMemoMarker = null;
        closeHighlight = null;
        closeLabel = null;
        closeCursor = null;
        itemCursor = null;
        lockedStoreroom = null;
        bag = null;
        titleCursor = null;
        titleButtonHighlight = null;
        titleButton = null;
        titleDialog = null;
    }

    private static void detach(DrawableNode node) {
        if (node != null) {
            node.detach();
        }
    }
}
