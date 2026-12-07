package scene;

import c.GameCanvas;

/**
 * The part that the player holds and the grid edits that move it.
 *
 * A held part is stored as the grid cell code it becomes. Moving a part
 * already on the grid uses moveStep: 1 while it is lifted and 2 briefly
 * while it is put down. A part taken from the tray sets trayPartHeld.
 * The return position lets the back key undo the latest change.
 */
final class StoreroomPartMoves {
    private final StoreroomScene scene;
    int moveStep;
    int trayPartHeld;
    // The held part's grid cell code, or zero after a placement. A refused
    // lift leaves the refused cell's code here although nothing is held.
    int heldCell;
    private int liftedRow;
    private int liftedColumn;
    private int returnRow;
    private int returnColumn;
    private int returnCursorColumn;
    private int returnCursorRow;

    StoreroomPartMoves(StoreroomScene scene) {
        this.scene = scene;
    }

    /** Drop any held part for a new visit. */
    void reset() {
        trayPartHeld = 0;
        heldCell = 0;
        liftedRow = 0;
        liftedColumn = 0;
        moveStep = 0;
        rememberReturnPosition(0, 0, 0, 0);
    }

    boolean isHoldingPart() {
        return moveStep == 1 || trayPartHeld == 1;
    }

    /** Record where the latest change can be undone and the slot to focus. */
    private void rememberReturnPosition(int cursorColumn, int cursorRow, int row, int column) {
        returnCursorColumn = cursorColumn;
        returnCursorRow = cursorRow;
        returnRow = row;
        returnColumn = column;
    }

    /** Draw the held part over the focused slot, or hide it. */
    void showHeldPart(GameCanvas game) {
        StoreroomCursor cursor = scene.cursor;
        if (moveStep == 1) {
            scene.pieces.refresh(game);
            scene.pieces.showHeldPart(heldCell - 2, cursor.column, cursor.row);
        } else if (trayPartHeld == 1) {
            scene.pieces.showHeldPart(heldCell - 2, cursor.column, cursor.row);
        } else {
            scene.view.heldPart.setVisible(false);
        }
    }

    /**
     * Put the held part in the first empty slot on the update that solves
     * the room.
     *
     * Nothing happens when {@code moveStep} and {@code heldCell} are both
     * zero. A stale hole or floorboard code from a refused lift therefore
     * adds a floorboard part.
     */
    void returnHeldPartAfterSolve() {
        // Cell codes 3 to 6 give parts 1 to 4 after subtracting 2. Cell code
        // 8 (floorboard) gives 6. That is the hammer's ID. It maps to
        // PART_FLOORBOARD instead.
        int partId = heldCell - 2;
        if (partId == 6) {
            partId = StoreroomParts.PART_FLOORBOARD;
        }

        if (moveStep != 0 || heldCell != 0) {
            moveStep = 0;
            scene.parts.returnToSlot(partId);
        }
    }

    /** Drop the part taken from the tray and append it to the parts. */
    void returnTrayPart() {
        moveStep = 0;
        trayPartHeld = 0;
        // Same mapping as in returnHeldPartAfterSolve.
        int partId = heldCell - 2;
        if (partId == 6) {
            partId = StoreroomParts.PART_FLOORBOARD;
        }

        scene.parts.append(partId);
    }

    /**
     * Swap the held part back to the return cell and focus its slot.
     *
     * Holding ends when the return cell was empty. Otherwise its part
     * becomes the held part.
     */
    void undoMove(GameCanvas game) {
        int[][] cells = scene.board.cells;
        int returnedCell = cells[returnRow][returnColumn];
        cells[returnRow][returnColumn] = heldCell;
        heldCell = returnedCell;
        if (heldCell == 0) {
            moveStep = 0;
        } else {
            scene.pieces.setHeldPartImage(scene.resources, heldCell - 2);
        }

        scene.cursor.setSlot(returnCursorColumn, returnCursorRow);
        scene.beam.restart();
        scene.pieces.refresh(game);
    }

    /**
     * Place the part taken from the tray in the focused slot.
     *
     * A floorboard only covers a hole. Otherwise nothing happens. Other
     * parts fill an empty slot or a slot with a floorboard. On a mirror the
     * two swap and the old mirror becomes a lifted part. On other cells the
     * part stays in hand. The confirm sound still plays and the return
     * position is still recorded.
     */
    void placeTrayPart(GameCanvas game) {
        StoreroomBoard board = scene.board;
        int row = scene.cursor.row * 2 + 1;
        int column = scene.cursor.column * 2 + 1;
        if (heldCell == StoreroomBoard.CELL_FLOORBOARD) {
            if (board.cellIs(StoreroomBoard.CELL_HOLE, row, column)) {
                StoreroomScene.playSound(StoreroomScene.CONFIRM_SOUND);
                board.cells[row][column] = heldCell;
                trayPartHeld = 0;
                heldCell = 0;
                game.saveData.getStoreroom().addFloorboardCell(row * 11 + column);
                scene.pieces.refresh(game);
                scene.beam.restart();
            }

            return;
        }

        StoreroomScene.playSound(StoreroomScene.CONFIRM_SOUND);
        if (board.cellIs(StoreroomBoard.CELL_EMPTY, row, column)
            || board.cellIs(StoreroomBoard.CELL_FLOORBOARD, row, column)) {
            board.cells[row][column] = heldCell;
            heldCell = 0;
            trayPartHeld = 0;
            scene.pieces.refresh(game);
            scene.beam.restart();
        } else if (isMirror(row, column)) {
            int swappedCell = board.cells[row][column];
            board.cells[row][column] = heldCell;
            heldCell = swappedCell;
            scene.pieces.setHeldPartImage(scene.resources, heldCell - 2);
            scene.pieces.refresh(game);
            scene.beam.restart();
            trayPartHeld = 0;
            moveStep = 1;
        }

        rememberReturnPosition(scene.cursor.column, scene.cursor.row, row, column);
    }

    private boolean isMirror(int row, int column) {
        StoreroomBoard board = scene.board;
        return board.cellIs(StoreroomBoard.CELL_MIRROR_UPPER_LEFT, row, column)
            || board.cellIs(StoreroomBoard.CELL_MIRROR_LOWER_RIGHT, row, column)
            || board.cellIs(StoreroomBoard.CELL_MIRROR_LOWER_LEFT, row, column)
            || board.cellIs(StoreroomBoard.CELL_MIRROR_UPPER_RIGHT, row, column);
    }

    /**
     * Lift the part in the focused slot. Call after moveStep becomes 1.
     *
     * Empty slots, holes, floorboards and the bulb cannot be lifted. A
     * refused lift resets moveStep but leaves the cell code in heldCell.
     */
    void liftGridPart() {
        StoreroomCursor cursor = scene.cursor;
        int[][] cells = scene.board.cells;
        liftedRow = cursor.row * 2 + 1;
        liftedColumn = cursor.column * 2 + 1;
        if (liftedColumn < 1) {
            liftedColumn = 1;
        } else if (liftedColumn > 9) {
            liftedColumn = 9;
        }

        if (liftedRow < 1) {
            liftedRow = 1;
        } else if (liftedRow > 7) {
            liftedRow = 7;
        }

        heldCell = cells[liftedRow][liftedColumn];
        if (heldCell != StoreroomBoard.CELL_EMPTY
            && heldCell != StoreroomBoard.CELL_HOLE
            && heldCell != StoreroomBoard.CELL_FLOORBOARD
            && heldCell != StoreroomBoard.CELL_BULB) {
            cells[liftedRow][liftedColumn] = 0;
            rememberReturnPosition(cursor.column, cursor.row, liftedRow, liftedColumn);
        } else {
            moveStep = 0;
        }

        if (moveStep == 1) {
            scene.beam.restart();
            StoreroomScene.playSound(StoreroomScene.CONFIRM_SOUND);
            scene.pieces.setHeldPartImage(scene.resources, heldCell - 2);
        }
    }

    /** Put the lifted part in the focused slot. Call when moveStep is 2. */
    void putDownLiftedPart(GameCanvas game) {
        StoreroomScene.playSound(StoreroomScene.CONFIRM_SOUND);
        if (heldCell == StoreroomBoard.CELL_FLOORBOARD) {
            putDownFloorboard(game);
        } else if (heldCell == StoreroomBoard.CELL_MIRROR_UPPER_LEFT
            || heldCell == StoreroomBoard.CELL_MIRROR_LOWER_RIGHT
            || heldCell == StoreroomBoard.CELL_MIRROR_LOWER_LEFT
            || heldCell == StoreroomBoard.CELL_MIRROR_UPPER_RIGHT) {
            putDownMirror();
        }

        scene.pieces.refresh(game);
    }

    /**
     * Cover a hole with a lifted floorboard, or put it back.
     *
     * Lifting skips floorboard cells, so this path appears unreachable. Its
     * save entry uses the lifted cell with row and column swapped.
     */
    private void putDownFloorboard(GameCanvas game) {
        int row = scene.cursor.row * 2 + 1;
        int column = scene.cursor.column * 2 + 1;
        if (scene.board.cellIs(StoreroomBoard.CELL_HOLE, row, column)) {
            scene.board.cells[row][column] = heldCell;
            scene.board.cells[liftedRow][liftedColumn] = 0;
            moveStep = 0;
            game.saveData.getStoreroom().addFloorboardCell(liftedColumn * 11 + liftedRow);
            scene.beam.restart();
        } else {
            scene.board.cells[liftedRow][liftedColumn] = heldCell;
            moveStep = 1;
            scene.beam.restart();
        }
    }

    /**
     * Put a lifted mirror in the focused slot.
     *
     * An empty slot or a floorboard takes the mirror. A hole or the bulb
     * refuses it. On another mirror the two swap and the old mirror becomes
     * the lifted part.
     */
    private void putDownMirror() {
        StoreroomBoard board = scene.board;
        StoreroomCursor cursor = scene.cursor;
        int row = cursor.row * 2 + 1;
        int column = cursor.column * 2 + 1;
        if (board.cellIs(StoreroomBoard.CELL_FLOORBOARD, row, column)) {
            board.cells[row][column] = heldCell;
            board.cells[liftedRow][liftedColumn] = 0;
            moveStep = 0;
            heldCell = 0;
            scene.beam.restart();
            rememberReturnPosition(cursor.column, cursor.row, row, column);
        } else if (board.cellIs(StoreroomBoard.CELL_BULB, row, column)
            || board.cellIs(StoreroomBoard.CELL_HOLE, row, column)) {
            moveStep = 1;
        } else if (board.cellIs(StoreroomBoard.CELL_EMPTY, row, column)) {
            int swappedCell = board.cells[row][column];
            board.cells[row][column] = heldCell;
            heldCell = swappedCell;
            moveStep = 0;
            scene.beam.restart();
            rememberReturnPosition(cursor.column, cursor.row, row, column);
        } else {
            int swappedCell = board.cells[row][column];
            board.cells[row][column] = heldCell;
            heldCell = swappedCell;
            moveStep = 1;
            scene.beam.restart();
            scene.pieces.setHeldPartImage(scene.resources, heldCell - 2);
            rememberReturnPosition(cursor.column, cursor.row, row, column);
        }
    }
}
