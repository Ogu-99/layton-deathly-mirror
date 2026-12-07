package scene;

import c.DrawableNode;
import c.ResourceArchive;

/**
 * The light beam that travels across the storeroom grid.
 *
 * The beam advances its head by one cell per board update. A mirror's
 * reflecting side starts a new segment in another direction. A wall, a
 * boundary or a mirror's back stops the head. The current segment then
 * stretches up to that obstacle. Directions are 0 up, 1 right, 2 down and
 * 3 left. Cells are 19 pixels apart.
 */
final class StoreroomBeam {
    private final StoreroomBeamStrokes strokes = new StoreroomBeamStrokes();
    int direction;
    int startDirection;
    int headColumn;
    int headRow;
    int startColumn;
    int startRow;
    boolean goalReached;
    // The stop shape found by the latest stepHead call, or -1 for none.
    // Shapes 0 to 3 are a boundary hit while moving up, right, down and
    // left. Shapes 4 to 7 are a wall hit while moving right, down, left
    // and up. Shapes 8 to 11 are a mirror back hit in the same order.
    private int stopShape;

    /** Clear the goal and restore the stroke state for a new visit. */
    void resetForVisit() {
        goalReached = false;
        strokes.resetForVisit();
    }

    /** Return the beam to the light source with one empty segment. */
    void restart() {
        goalReached = false;
        headColumn = startColumn;
        headRow = startRow;
        direction = startDirection;
        strokes.restart(headColumn, headRow, startDirection);
    }

    /**
     * Advance the head one cell and return a reflected direction, or -1.
     *
     * The head does not move after the goal is reached. A returned
     * direction is not applied here. The caller sets it after it has
     * updated the other displays.
     */
    int stepHead(StoreroomBoard board) {
        stopShape = -1;
        if (goalReached) {
            return -1;
        }

        switch (direction) {
            case 0:
                return stepUp(board);
            case 1:
                return stepRight(board);
            case 2:
                return stepDown(board);
            case 3:
                return stepLeft(board);
            default:
                return -1;
        }
    }

    private int stepUp(StoreroomBoard board) {
        headRow += -1;
        if (board.cellIs(StoreroomBoard.CELL_WALL, headRow, headColumn)) {
            headRow++;
            stopShape = 7;
        } else if (isBoundary(board)) {
            headRow++;
            stopShape = 0;
        } else if (board.cellIs(StoreroomBoard.CELL_MIRROR_UPPER_LEFT, headRow, headColumn)
            || board.cellIs(StoreroomBoard.CELL_MIRROR_UPPER_RIGHT, headRow, headColumn)) {
            headRow++;
            stopShape = 11;
        } else if (board.cellIs(StoreroomBoard.CELL_MIRROR_LOWER_RIGHT, headRow, headColumn)) {
            return 1;
        } else if (board.cellIs(StoreroomBoard.CELL_MIRROR_LOWER_LEFT, headRow, headColumn)) {
            return 3;
        } else if (headRow < 1) {
            headRow = 1;
        }

        return -1;
    }

    private int stepRight(StoreroomBoard board) {
        headColumn++;
        // The head stays in the wall cell. stretchSegment pulls it back.
        if (board.cellIs(StoreroomBoard.CELL_WALL, headRow, headColumn)) {
            stopShape = 4;
        }

        if (isBoundary(board)) {
            headColumn += -1;
            stopShape = 1;
        } else if (board.cellIs(StoreroomBoard.CELL_MIRROR_LOWER_RIGHT, headRow, headColumn)
            || board.cellIs(StoreroomBoard.CELL_MIRROR_UPPER_RIGHT, headRow, headColumn)) {
            stopShape = 8;
        } else if (board.cellIs(StoreroomBoard.CELL_MIRROR_UPPER_LEFT, headRow, headColumn)) {
            return 0;
        } else if (board.cellIs(StoreroomBoard.CELL_MIRROR_LOWER_LEFT, headRow, headColumn)) {
            return 2;
        } else if (headColumn > 10) {
            headColumn = 10;
        }

        return -1;
    }

    private int stepDown(StoreroomBoard board) {
        headRow++;
        if (board.cellIs(StoreroomBoard.CELL_WALL, headRow, headColumn)) {
            headRow += -1;
            stopShape = 5;
        } else if (isBoundary(board)) {
            headRow += -1;
            stopShape = 2;
        } else if (board.cellIs(StoreroomBoard.CELL_MIRROR_LOWER_RIGHT, headRow, headColumn)
            || board.cellIs(StoreroomBoard.CELL_MIRROR_LOWER_LEFT, headRow, headColumn)) {
            headRow += -1;
            stopShape = 9;
        } else if (board.cellIs(StoreroomBoard.CELL_MIRROR_UPPER_LEFT, headRow, headColumn)) {
            return 3;
        } else if (board.cellIs(StoreroomBoard.CELL_MIRROR_UPPER_RIGHT, headRow, headColumn)) {
            return 1;
        } else if (headRow > 8) {
            headRow = 8;
        }

        return -1;
    }

    private int stepLeft(StoreroomBoard board) {
        headColumn += -1;
        // The head stays in the wall cell. stretchSegment pulls it back.
        if (board.cellIs(StoreroomBoard.CELL_WALL, headRow, headColumn)) {
            stopShape = 6;
        }

        if (isBoundary(board)) {
            headColumn++;
            stopShape = 3;
        } else if (board.cellIs(StoreroomBoard.CELL_MIRROR_UPPER_LEFT, headRow, headColumn)
            || board.cellIs(StoreroomBoard.CELL_MIRROR_LOWER_LEFT, headRow, headColumn)) {
            stopShape = 10;
        } else if (board.cellIs(StoreroomBoard.CELL_MIRROR_LOWER_RIGHT, headRow, headColumn)) {
            return 2;
        } else if (board.cellIs(StoreroomBoard.CELL_MIRROR_UPPER_RIGHT, headRow, headColumn)) {
            return 0;
        } else if (headColumn < 1) {
            headColumn = 1;
        }

        return -1;
    }

    private boolean isBoundary(StoreroomBoard board) {
        return board.cellIs(StoreroomBoard.CELL_SIDE_BOUNDARY, headRow, headColumn)
            || board.cellIs(StoreroomBoard.CELL_END_BOUNDARY, headRow, headColumn);
    }

    /**
     * Stretch the current segment from the previous one to the head.
     *
     * Horizontal stops at walls and mirror backs pull the head back one
     * column here. Vertical stops already did so in stepHead.
     */
    void stretchSegment() {
        if (stopShape != -1) {
            if (stopShape == 4 || stopShape == 8) {
                headColumn--;
            }

            if (stopShape == 6 || stopShape == 10) {
                headColumn++;
            }
        }

        strokes.stretch(stopShape, direction, headColumn * 19 + 25, headRow * 19 + 18);
    }

    /** Start the next segment at the head. */
    void addSegment() {
        strokes.addSegment(headColumn * 19 + 25, headRow * 19 + 18);
    }

    void flickerEdges() {
        strokes.flickerEdges();
    }

    /** Create the beam's nodes. The head must be at the light source. */
    void build(DrawableNode background, ResourceArchive resources) {
        strokes.build(background, resources, headColumn, headRow, startDirection);
    }

    void releaseStrokes() {
        strokes.releaseStrokes();
    }

    void releaseSourceMarker() {
        strokes.releaseSourceMarker();
    }
}
