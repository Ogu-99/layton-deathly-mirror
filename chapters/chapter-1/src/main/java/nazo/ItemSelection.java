package nazo;

import c.GameCanvas;

/**
 * Player selection within a {@link PuzzleItemGroup}.
 *
 * Items have a menu column and row. Direction keys move the highlight
 * between those positions. Number keys 1, 2, 4 and 5 are shortcuts for a
 * two-by-two grid. Select chooses the highlighted button.
 */
final class ItemSelection {
    /** Pressed-key masks for number keys 1, 2, 4 and 5. */
    private static final int[] SHORTCUT_KEY_MASKS = new int[]{2, 4, 16, 32};

    private ItemSelection() {
    }

    /** See {@link PuzzleItemGroup#chooseHighlighted}. */
    static String chooseHighlighted(PuzzleItemGroup group) {
        String result = "";
        if (group.kind != PuzzleItemGroup.KIND_BUTTONS) {
            return result;
        }

        for (int item = 0; item < group.itemCount; item++) {
            PuzzleItem button = group.items[item];
            if (button.state == PuzzleItem.BUTTON_HIGHLIGHTED || button.state == PuzzleItem.BUTTON_CHOSEN) {
                button.state = PuzzleItem.BUTTON_CHOSEN;
                result = button.result;
                if (group.chosenButtonShift == 1) {
                    button.pressOffsetX = 1;
                    button.pressOffsetY = 1;
                }
            }
        }

        return result;
    }

    /**
     * Move the highlight from the first highlighted item.
     *
     * A reached item becomes current and moves in front of the others. The
     * next group update shows the new highlight. If no item is reached, an
     * image-page group moves its current page in front. A shown image page
     * counts as highlighted because its state is also 1.
     *
     * @param wrap whether the search continues from the opposite edge
     * @return false if nothing is highlighted or no visible item was reached
     */
    static boolean move(PuzzleItemGroup group, GameCanvas canvas, boolean wrap) {
        PuzzleItem[] items = group.items;
        int[] columns = new int[group.itemCount];
        int[] rows = new int[group.itemCount];
        for (int item = 0; item < group.itemCount; item++) {
            columns[item] = items[item].column;
            rows[item] = items[item].row;
        }

        int column = -1;
        int row = -1;
        for (int item = 0; item < group.itemCount; item++) {
            if (items[item].state == PuzzleItem.BUTTON_HIGHLIGHTED) {
                column = items[item].column;
                row = items[item].row;
                break;
            }
        }

        if (column == -1 && row == -1) {
            return false;
        }

        int next = canvas.findNextMenuItemAt(column, row, columns, rows, wrap);
        if (next != -1 && items[next].isVisible()) {
            group.currentIndex = next;
            group.container.addChild(items[next]);
            return true;
        }

        if (group.kind == PuzzleItemGroup.KIND_IMAGE_PAGES) {
            group.container.addChild(items[group.currentIndex]);
        }

        return false;
    }

    /**
     * Make the last visible item whose shortcut key was pressed current.
     *
     * A key index is the column plus twice the row. Indices 0 to 3 select
     * keys 1, 2, 4 and 5. A visible item at column 2 and row 0 therefore
     * shares key 4 with column 0 and row 1. A visible item whose index is
     * outside 0 to 3 throws an exception.
     *
     * @return the result of the last matching item, or an empty string
     */
    static String selectByShortcut(PuzzleItemGroup group, int pressedKeys) {
        String result = "";

        for (int item = 0; item < group.itemCount; item++) {
            PuzzleItem candidate = group.items[item];
            if (candidate.isVisible()) {
                int keyIndex = candidate.column + candidate.row * 2;
                if ((pressedKeys & SHORTCUT_KEY_MASKS[keyIndex]) != 0) {
                    result = candidate.result;
                    group.currentIndex = item;
                }
            }
        }

        return result;
    }
}
