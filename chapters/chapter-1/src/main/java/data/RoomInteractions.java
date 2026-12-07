package data;

import java.util.Arrays;

/**
 * Interactive room spots and the caption strings that name them.
 *
 * The room script fills both tables with {@code addEvent}, {@code addPot}
 * and {@code Return}. Each table holds 32 entries. Kind -1 marks a slot
 * with no event, such as the return button. Kinds 100 and 101 are pots.
 * Navigation uses logical columns and rows. Drawing uses pixel positions.
 */
public final class RoomInteractions {
    private int count = 0;
    private int[] kinds = new int[32];
    private int[] eventIds = new int[32];
    private int[][] positions = new int[32][2];
    private int[] captionIndices = new int[32];
    private int[] columns = new int[32];
    private int[] rows = new int[32];
    private int deviceActionMode = 0;
    private int captionCount = 0;
    private String[] captions = new String[32];

    /** Clear interaction slots while retaining their separate caption table. */
    public final void clear() {
        for (int index = 0; index < 32; index++) {
            this.kinds[index] = 0;
            this.eventIds[index] = 0;
            this.positions[index][0] = 0;
            this.positions[index][1] = 0;
            this.captionIndices[index] = 0;
            this.columns[index] = -1;
            this.rows[index] = -1;
        }

        this.deviceActionMode = 0;
        this.count = 0;
    }

    /**
     * Append an interaction and set the room's device-action mode.
     *
     * The room keeps one mode, so the last call wins. The script byte read
     * before the mode arrives as {@code unusedScriptByte}. Chapter 1
     * ignores it.
     */
    public final void addWithDeviceAction(
        int kind,
        int eventId,
        int column,
        int row,
        int x,
        int y,
        int captionIndex,
        int unusedScriptByte,
        int deviceActionMode
    ) {
        this.deviceActionMode = deviceActionMode;
        this.add(kind, eventId, column, row, x, y, captionIndex);
    }

    /** Append a script interaction. Ignore additions after 32 slots. */
    public final void add(int kind, int eventId, int column, int row, int x, int y, int captionIndex) {
        if (this.count < 32) {
            this.kinds[this.count] = kind;
            this.eventIds[this.count] = eventId;
            this.positions[this.count][0] = x;
            this.positions[this.count][1] = y;
            this.captionIndices[this.count] = captionIndex;
            this.columns[this.count] = column;
            this.rows[this.count] = row;
            this.count++;
        }
    }

    /**
     * Return the device-action mode that the game loop checks.
     *
     * Mode 0 waits for the phone to fold and reopen. Mode 2 waits about 30
     * seconds. The mode only matters while a device action is pending.
     */
    public final int getDeviceActionMode() {
        return this.deviceActionMode;
    }

    /** Return the interaction kind. Kind -1 has no event to run. */
    public final int kind(int index) {
        return this.kinds[index];
    }

    /** Return the script event ID assigned to an interaction slot. */
    public final int eventId(int index) {
        return this.eventIds[index];
    }

    public final int size() {
        return this.count;
    }

    /** Return a fresh [x + 11, y] position for the interaction caption. */
    public final int[] captionPosition(int index) {
        if (index < 0 || index >= count) {
            throw new ArrayIndexOutOfBoundsException(index);
        }

        // The caption anchor sits eleven pixels right of the hotspot.
        return new int[]{positions[index][0] + 11, positions[index][1]};
    }

    /** Return the zero-based caption index, or -1 for no caption. */
    public final int captionIndex(int index) {
        return this.captionIndices[index];
    }

    /** Return a copy of the active navigation columns. */
    public final int[] navigationColumns() {
        return Arrays.copyOf(columns, count);
    }

    /** Return a copy of the active navigation rows. */
    public final int[] navigationRows() {
        return Arrays.copyOf(rows, count);
    }

    /** Return copies of the active [x, y] positions in room pixels. */
    public final int[][] positions() {
        int[][] copy = new int[count][];
        for (int index = 0; index < count; index++) {
            copy[index] = positions[index].clone();
        }

        return copy;
    }

    /** Append text and return its one-based index, or zero when full. */
    public final int addCaption(String text) {
        if (this.captionCount >= 32) {
            return 0;
        }

        this.captions[this.captionCount] = text;
        this.captionCount++;
        return this.captionCount;
    }

    /** Clear caption strings without changing the interaction slots. */
    public final void clearCaptions() {
        Arrays.fill(captions, "");
        captionCount = 0;
    }

    /** Return a caption by its zero-based index. */
    public final String caption(int index) {
        return this.captions[index];
    }
}
