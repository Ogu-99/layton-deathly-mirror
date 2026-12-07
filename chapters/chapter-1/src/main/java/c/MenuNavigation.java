package c;

/** Directional selection among the integer coordinates of a menu. */
final class MenuNavigation {
    // DoJa directional keys occupy bits 16 through 19 of the keypad mask.
    private static final int LEFT = 1 << 16;
    private static final int UP = 1 << 17;
    private static final int RIGHT = 1 << 18;
    private static final int DOWN = 1 << 19;

    private MenuNavigation() {
    }

    /**
     * Return the index of the item reached from (x, y) by a directional key.
     *
     * Parallel arrays give each item's column and row. Up wins over Down,
     * Down over Left and Left over Right when several bits are set. Return
     * -1 when no direction is set, no item is found or the move would land
     * on the start item.
     *
     * With {@code wrap} set, a failed search tries one cell on the opposite
     * edge. That cell takes the extreme column or row of the whole menu and
     * keeps the other coordinate. No nearby search follows.
     */
    static int findNext(int keys, int x, int y, int[] columns, int[] rows, boolean wrap) {
        int dx = 0;
        int dy = 0;
        if ((keys & UP) != 0) {
            dy = -1;
        } else if ((keys & DOWN) != 0) {
            dy = 1;
        } else if ((keys & LEFT) != 0) {
            dx = -1;
        } else if ((keys & RIGHT) != 0) {
            dx = 1;
        } else {
            return -1;
        }

        int index = findNearby(x, y, dx, dy, columns, rows);
        if (index == -1 && wrap) {
            int edgeX = dx == 0 ? x : oppositeEdge(x, dx, columns);
            int edgeY = dy == 0 ? y : oppositeEdge(y, dy, rows);
            index = indexAt(edgeX, edgeY, columns, rows);
        }
        if (index != -1 && columns[index] == x && rows[index] == y) {
            return -1;
        }

        return index;
    }

    private static int findNearby(int x, int y, int dx, int dy, int[] columns, int[] rows) {
        int index = indexAt(x + dx, y + dy, columns, rows);

        // After the adjacent cell the search makes four passes. Each pass
        // checks one cell farther straight ahead, then the two cells beside
        // the line one step short of it. Keep that order for irregular menus.
        for (int band = 0; index == -1 && band < 4; band++) {
            for (int probe = 0; index == -1 && probe < 3; probe++) {
                int offsetX = dx * (band + 1);
                int offsetY = dy * (band + 1);
                if (probe == 0) {
                    offsetX += dx;
                    offsetY += dy;
                } else if (dx != 0) {
                    offsetY = probe == 1 ? dx : -dx;
                } else {
                    offsetX = probe == 1 ? dy : -dy;
                }

                index = indexAt(x + offsetX, y + offsetY, columns, rows);
            }
        }

        return index;
    }

    private static int oppositeEdge(int coordinate, int direction, int[] positions) {
        int edge = coordinate;
        for (int position : positions) {
            if (direction < 0 && position > edge || direction > 0 && position < edge) {
                edge = position;
            }
        }

        return edge;
    }

    private static int indexAt(int x, int y, int[] columns, int[] rows) {
        for (int index = 0; index < columns.length; index++) {
            if (columns[index] == x && rows[index] == y) {
                return index;
            }
        }

        return -1;
    }
}
