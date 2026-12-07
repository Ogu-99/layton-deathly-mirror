package data;

import java.util.Arrays;

/**
 * Saved progress of the storeroom light puzzle.
 *
 * Each SaveData owns one instance. SaveDataCodec reads and writes its fields
 * through package access in the slot's fixed byte order. Every value is
 * stored as one unsigned byte.
 */
public final class StoreroomProgress {
    private static final int SLOT_COUNT = 20;

    // One from a new game until the storeroom first opens. Zero afterward.
    int introPending;
    // The bag menu's storeroom entry. See setMenuState.
    int menuState;
    // Part IDs of the unplaced parts in twenty slots. Zero marks an empty
    // slot. The storeroom replaces this array when it restores the parts.
    int[] parts = new int[SLOT_COUNT];
    // Every part received, in the order received. A storeroom reset copies
    // these IDs back to the unplaced parts.
    int[] collectedParts = new int[SLOT_COUNT];
    // Cell codes of the storeroom grid as [row][column]. The storeroom
    // writes them when it closes.
    int[][] cells = new int[9][11];
    // Cell indexes (row * 11 + column) that show a floorboard. Zero is empty.
    int[] floorboardCells = new int[SLOT_COUNT];
    // Three after the storeroom is solved and zero before.
    int solvedState;

    StoreroomProgress() {
    }

    /**
     * Clear the storeroom progress for a new game.
     *
     * The tutorial shows again on the next visit. The bag menu locks the
     * storeroom until the next part arrives.
     */
    void reset() {
        introPending = 1;
        menuState = 0;
        solvedState = 0;
        for (int[] row : cells) {
            Arrays.fill(row, 0);
        }

        Arrays.fill(parts, 0);
        Arrays.fill(collectedParts, 0);
        Arrays.fill(floorboardCells, 0);
    }

    /** Mark the storeroom introduction as shown. */
    public void clearIntroPending() {
        this.introPending = 0;
    }

    /**
     * Return one before the storeroom first opens and zero afterward.
     *
     * While the value is one the storeroom shows its tutorial. It also
     * loads the map file's grid instead of the saved cells.
     */
    public int getIntroPending() {
        return this.introPending;
    }

    /**
     * Set the storeroom entry state that the bag menu shows.
     *
     * Zero shows a locked icon that the bag cursor skips. One adds a "NEW"
     * marker for a received part. Two means visited and unsolved. Three
     * means solved.
     */
    public void setMenuState(int state) {
        this.menuState = state;
    }

    /** Return the bag menu's storeroom entry state. */
    public int getMenuState() {
        return this.menuState;
    }

    /** Store a cell code for row 0 to 8 and column 0 to 10 of the grid. */
    public void setCell(int row, int column, int cell) {
        this.cells[row][column] = cell;
    }

    /** Return the saved cell code at a grid row and column. */
    public int getCell(int row, int column) {
        return this.cells[row][column];
    }

    /**
     * Give the player a storeroom part and mark it as new in the bag menu.
     *
     * Part IDs 1 to 4 are mirror pieces, 5 a floorboard and 6 the hammer.
     * The part also enters the collection that a storeroom reset restores.
     * Nothing changes when all twenty slots are full.
     */
    public void addPart(int partId) {
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            if (this.parts[slot] == 0) {
                this.setMenuState(1);
                this.parts[slot] = partId;
                this.recordCollectedPart(partId);
                return;
            }
        }
    }

    /** Set an unplaced part slot. Zero empties it. */
    public void setPart(int slot, int partId) {
        this.parts[slot] = partId;
    }

    /** Return the part ID in a slot, or zero for an empty slot. */
    public int getPart(int slot) {
        return this.parts[slot];
    }

    /** Replace the unplaced parts with a copy of every collected part. */
    public void restoreCollectedParts() {
        this.parts = this.collectedParts.clone();
    }

    private void recordCollectedPart(int partId) {
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            if (this.collectedParts[slot] == 0) {
                this.collectedParts[slot] = partId;
                return;
            }
        }
    }

    /**
     * Record a cell index (row * 11 + column) that shows a floorboard.
     *
     * The index fills the first empty entry. Nothing changes when all
     * twenty entries are used.
     */
    public void addFloorboardCell(int cellIndex) {
        for (int entry = 0; entry < SLOT_COUNT; entry++) {
            if (this.floorboardCells[entry] == 0) {
                this.floorboardCells[entry] = cellIndex;
                return;
            }
        }
    }

    /** Return a recorded floorboard cell index, or zero for an empty entry. */
    public int getFloorboardCell(int entry) {
        return this.floorboardCells[entry];
    }

    public void clearFloorboardCells() {
        Arrays.fill(this.floorboardCells, 0);
    }

    /** Set the storeroom result. The storeroom writes three when solved. */
    public void setSolvedState(int state) {
        this.solvedState = state;
    }

    /** Return three after the storeroom is solved and zero before. */
    public int getSolvedState() {
        return this.solvedState;
    }
}
