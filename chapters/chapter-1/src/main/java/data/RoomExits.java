package data;

import java.util.Arrays;

/**
 * The eight exit slots populated by room scripts.
 *
 * Navigation uses logical columns and rows. Drawing uses pixel positions.
 * Slot access is zero-based. Position arrays remain live for the callers.
 */
public final class RoomExits {
    private int count = 0;
    private int[] destinations = new int[8];
    private int[] columns = new int[8];
    private int[] rows = new int[8];
    private int[][] positions = new int[8][2];
    private int[] arrowTypes = new int[8];

    /** Clear all eight slots and reset their navigation coordinates to -1. */
    public final void clear() {
        for (int index = 0; index < 8; index++) {
            this.destinations[index] = 0;
            this.columns[index] = -1;
            this.rows[index] = -1;
            this.positions[index][0] = 0;
            this.positions[index][1] = 0;
            this.arrowTypes[index] = 0;
        }

        this.count = 0;
    }

    public final int size() {
        return this.count;
    }

    /** Return the destination room ID of a zero-based exit slot. */
    public final int destinationRoomId(int index) {
        return this.destinations[index];
    }

    /** Return the live [x, y] position in room pixels for an exit slot. */
    public final int[] position(int index) {
        return this.positions[index];
    }

    /** Return a copy of the active navigation columns. */
    public final int[] navigationColumns() {
        return Arrays.copyOf(columns, count);
    }

    /** Return a copy of the active navigation rows. */
    public final int[] navigationRows() {
        return Arrays.copyOf(rows, count);
    }

    /** Return the arrow sprite type from the addExit command. */
    public final int arrowType(int index) {
        return this.arrowTypes[index];
    }

    /** Append an exit. Ignore additions after the eight-slot limit. */
    public final void add(int roomId, int column, int row, int x, int y, int arrowType) {
        if (this.count < 8) {
            this.destinations[this.count] = roomId;
            this.columns[this.count] = column;
            this.rows[this.count] = row;
            this.positions[this.count][0] = x;
            this.positions[this.count][1] = y;
            this.arrowTypes[this.count] = arrowType;
            this.count++;
        }
    }
}
