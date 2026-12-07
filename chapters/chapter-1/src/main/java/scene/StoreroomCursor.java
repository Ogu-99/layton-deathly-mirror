package scene;

/**
 * Focus in the storeroom: a part slot, a top-bar button or the diary button.
 *
 * Slot columns are 0 to 4 and slot rows are 0 to 3. A slot covers grid
 * row {@code row * 2 + 1} and grid column {@code column * 2 + 1}. The top
 * bar holds the reset button (selection 0) and the back button
 * (selection 1).
 */
final class StoreroomCursor {
    int column;
    int row;
    boolean topBarFocused;
    int topBarSelection;
    // Set while the diary button is drawn pressed. Opening the diary sets
    // it and closing the diary clears it.
    boolean jenniferButtonPressed;
    private int arrowLift = 0;
    private int arrowBobFrame = 0;

    /** Restore focus for a new storeroom visit. */
    void reset() {
        topBarFocused = false;
        selectTopBarButton(0);
        setSlot(0, 0);
        arrowBobFrame = 0;
        arrowLift = 0;
    }

    void setSlot(int column, int row) {
        this.column = column;
        this.row = row;
    }

    /** Move between slot columns. Return false when clamped at an edge. */
    boolean moveColumn(int delta) {
        boolean moved = true;
        column += delta;
        if (column < 0) {
            column = 0;
            moved = false;
        } else if (column > 4) {
            column = 4;
            moved = false;
        }

        return moved;
    }

    /** Move between slot rows. Return false when clamped at an edge. */
    boolean moveRow(int delta) {
        boolean moved = true;
        row += delta;
        if (row < 0) {
            row = 0;
            moved = false;
        } else if (row > 3) {
            row = 3;
            moved = false;
        }

        return moved;
    }

    /** Select a top-bar button. This also releases the diary button. */
    void selectTopBarButton(int selection) {
        topBarSelection = selection;
        jenniferButtonPressed = false;
    }

    void leaveTopBar() {
        topBarFocused = false;
    }

    /**
     * Place the slot arrow above the focused slot and advance its bob.
     *
     * While idle the arrow repeats a 21-update cycle. It rests for two
     * updates, sits 8 pixels high for twelve and sinks one pixel per update
     * for seven. It stays 8 pixels high while a part is held.
     */
    void updateArrow(StoreroomView view, boolean holdingPart) {
        view.boardCursor.setPosition(column * 38 + 37, row * 38 + 20 + arrowLift);
        if (!holdingPart) {
            if (arrowBobFrame > 0) {
                arrowBobFrame = -20;
            } else {
                arrowLift = arrowBobFrame;
                if (arrowBobFrame < -8) {
                    arrowLift = -8;
                }
            }

            arrowBobFrame++;
        } else {
            arrowLift = -8;
        }
    }
}
