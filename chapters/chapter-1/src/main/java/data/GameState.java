package data;

import c.GameCanvas;
import java.util.Arrays;

/**
 * Mutable story, event and puzzle state owned by the game loop.
 *
 * Room definitions and dialogue choices have separate lifetimes. Capturing
 * or restoring a save shares the progress arrays rather than copying them.
 */
public final class GameState {
    public final RoomExits exits = new RoomExits();
    public final RoomInteractions interactions = new RoomInteractions();
    public final RoomLayout room = new RoomLayout();
    public final DialogueChoices choices = new DialogueChoices();
    // Zero until set, 1 while a device action is pending and 2 when done.
    private int deviceActionState;
    private long deviceActionStartMillis = 0L;
    private int roomEntryFlag;
    private int scriptContext;
    private int gameMode;
    private int memoUpdateCount;
    private int storyStage;
    private int[] storyFlagBytes = new int[128];
    private int[] eventFlagBytes = new int[512];
    private int currentEventId;
    private int[] condition10FlagBytes = new int[32];
    private int[] puzzleFlagBytes = new int[256];
    private int[] puzzleRewardFlagBytes = new int[256];
    private int currentPuzzleId;
    private int[] itemFlags = new int[2];

    /**
     * Set the device-action state checked by the game loop.
     *
     * The loop completes a pending action (1) by setting 2. Nothing in this
     * chapter sets 1, so the room's device-action modes never complete.
     */
    public final void setDeviceActionState(int state) {
        this.deviceActionState = state;
    }

    public final int getDeviceActionState() {
        return this.deviceActionState;
    }

    /**
     * Set the wall-clock start of a timed device action in milliseconds.
     *
     * Only the loop writes this value, and it writes zero on completion.
     */
    public final void setDeviceActionStartMillis(long startMillis) {
        this.deviceActionStartMillis = startMillis;
    }

    public final long getDeviceActionStartMillis() {
        return this.deviceActionStartMillis;
    }

    /** Set the room-entry flag consumed by script condition 13. */
    public final void setRoomEntryFlag(int flag) {
        this.roomEntryFlag = flag;
    }

    /** Return whether a room change has left its entry flag set. */
    public final boolean isNewRoomEntry() {
        return this.roomEntryFlag == 1;
    }

    /** Set the script context: zero for room actions or one for puzzles. */
    public final void setScriptContext(int context) {
        this.scriptContext = context;
    }

    /** Return whether the script is running in the requested context. */
    public final boolean isScriptContext(int context) {
        return this.scriptContext == context;
    }

    /** Select the destination mode used when an event script ends. */
    public final void setGameMode(int mode) {
        this.gameMode = mode;
    }

    public final int getGameMode() {
        return this.gameMode;
    }

    public final void advanceMemoUpdateCount() {
        this.memoUpdateCount++;
    }

    /**
     * Compare the memo update count with a value.
     *
     * Comparison 0 tests equal, 1 less than, 2 greater than, 3 at most and
     * 4 at least. Any other comparison is false.
     */
    public final boolean compareMemoUpdateCount(int value, int comparison) {
        return switch (comparison) {
            case 0 -> memoUpdateCount == value;
            case 1 -> memoUpdateCount < value;
            case 2 -> memoUpdateCount > value;
            case 3 -> memoUpdateCount <= value;
            case 4 -> memoUpdateCount >= value;
            default -> false;
        };
    }

    public final int getMemoUpdateCount() {
        return this.memoUpdateCount;
    }

    public final void setStoryStage(int stage) {
        this.storyStage = stage;
    }

    public final int getStoryStage() {
        return this.storyStage;
    }

    /** Return whether the stage set by {@code setStory} equals the value. */
    public final boolean isStoryStage(int stage) {
        return this.storyStage == stage;
    }

    /** Set one story flag by its zero-based bit index. */
    public final void setStoryFlag(int flagId) {
        this.setStoryFlag(flagId, true);
    }

    /** Set or clear one story flag by its zero-based bit index. */
    public final void setStoryFlag(int flagId, boolean enabled) {
        int bit = flagId % 8;
        if (enabled) {
            this.storyFlagBytes[flagId / 8] = this.storyFlagBytes[flagId / 8] | 1 << bit;
        } else {
            this.storyFlagBytes[flagId / 8] = this.storyFlagBytes[flagId / 8] & ~(1 << bit);
        }
    }

    /** Return whether the selected story bit is set. */
    public final boolean hasStoryFlag(int flagId) {
        int flags = this.storyFlagBytes[flagId / 8];
        int bit = flagId % 8;
        return (flags & 1 << bit) != 0;
    }

    /** Return live story bytes. Save data shares this array by reference. */
    public final int[] getStoryFlagBytes() {
        return this.storyFlagBytes;
    }

    public final void setCurrentEventId(int eventId) {
        this.currentEventId = eventId;
    }

    public final int getCurrentEventId() {
        return this.currentEventId;
    }

    /** OR the low eight flag bits into an event entry. */
    public final void addEventFlags(int eventId, int flags) {
        this.eventFlagBytes[eventId] = this.eventFlagBytes[eventId] | flags & 0xFF;
    }

    /** Return whether any requested bit is set for the event. */
    public final boolean hasEventFlags(int eventId, int mask) {
        return (this.eventFlagBytes[eventId] & mask) != 0;
    }

    /** Return live event bytes. Save data shares this array by reference. */
    public final int[] getEventFlagBytes() {
        return this.eventFlagBytes;
    }

    /** Test the saved bitset used by script condition 10. */
    public final boolean hasCondition10Flag(int flagId) {
        int flags = this.condition10FlagBytes[flagId / 8];
        int bit = flagId % 8;
        return (flags & 1 << bit) != 0;
    }

    /** Return the live condition-10 bitset. Its gameplay role is unresolved. */
    public final int[] getCondition10FlagBytes() {
        return this.condition10FlagBytes;
    }

    public final void setCurrentPuzzleId(int puzzleId) {
        this.currentPuzzleId = puzzleId;
    }

    public final int getCurrentPuzzleId() {
        return this.currentPuzzleId;
    }

    /** OR the low eight flag bits into a puzzle entry. */
    public final void addPuzzleFlags(int puzzleId, int flags) {
        this.puzzleFlagBytes[puzzleId] = this.puzzleFlagBytes[puzzleId] | flags & 0xFF;
    }

    /** Return live puzzle bytes. Save data shares this array by reference. */
    public final int[] getPuzzleFlagBytes() {
        return this.puzzleFlagBytes;
    }

    /** Return whether any requested bit is set for the puzzle. */
    public final boolean hasPuzzleFlags(int puzzleId, int mask) {
        return (this.puzzleFlagBytes[puzzleId] & mask) != 0;
    }

    /** Test flag bits on the puzzle selected by {@code CQuestion}. */
    public final boolean currentPuzzleHasFlags(int mask) {
        return this.hasPuzzleFlags(this.currentPuzzleId, mask);
    }

    /** OR the low eight flag bits into a puzzle reward entry. */
    public final void addPuzzleRewardFlags(int puzzleId, int flags) {
        this.puzzleRewardFlagBytes[puzzleId] = this.puzzleRewardFlagBytes[puzzleId] | flags & 0xFF;
    }

    /**
     * Return the live puzzle reward bytes shared with save data.
     *
     * Chapter 1 sets only bits 64 and 128. They record the shown reward
     * index. That is the mistake count whose picarat reward the player last
     * confirmed on the picarat page.
     */
    public final int[] getPuzzleRewardFlagBytes() {
        return this.puzzleRewardFlagBytes;
    }

    /** Store the {@code setItemFlg} value for item slot 0 or 1. */
    public final void setItemFlag(int itemId, int value) {
        this.itemFlags[itemId] = value;
    }

    /** Return the live item flags shared with save data. */
    public final int[] getItemFlags() {
        return this.itemFlags;
    }

    /**
     * Reset persistent progress while keeping room and dialogue setup.
     * The current puzzle ID, script context and game mode stay unchanged.
     */
    public final void resetProgress() {
        currentEventId = 0;
        Arrays.fill(puzzleFlagBytes, 0);
        Arrays.fill(puzzleRewardFlagBytes, 0);
        Arrays.fill(eventFlagBytes, 0);

        // Event zero is the opening event. Its completed bit starts set.
        eventFlagBytes[0] = 2;
        memoUpdateCount = 0;
        storyStage = 0;
        Arrays.fill(storyFlagBytes, 0);
        Arrays.fill(itemFlags, 0);
        Arrays.fill(condition10FlagBytes, 0);
    }

    /** Restore progress by sharing the arrays owned by the loaded save. */
    public final void restoreFromSave(GameCanvas game) {
        this.storyStage = game.saveData.getStoryStage();
        this.memoUpdateCount = game.saveData.getMemoUpdateCount();
        this.storyFlagBytes = game.saveData.getStoryFlagBytes();
        this.itemFlags = game.saveData.getItemFlags();
        this.eventFlagBytes = game.saveData.getEventFlagBytes();
        this.condition10FlagBytes = game.saveData.getCondition10FlagBytes();
        this.puzzleFlagBytes = game.saveData.getPuzzleFlagBytes();
        this.puzzleRewardFlagBytes = game.saveData.getPuzzleRewardFlagBytes();
    }
}
