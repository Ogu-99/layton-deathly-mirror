package data;

import c.GameCanvas;
import c.Scratchpad;
import com.nttdocomo.ui.IApplication;
import java.util.Arrays;

/**
 * Player progress stored in one 4096-byte slot of the save file.
 *
 * Load a slot or call {@link #resetForNewGame} before saving.
 * {@link SaveDataCodec} reads and writes the package-private fields.
 * Unresolved fields keep their generated names.
 */
public final class SaveData {
    String playerName;
    int playTimeMillis;
    // The picarat name is inferred from the puzzle reward path in PuzzleScene.
    int picarats;
    int hintCoins;
    int solvedPuzzleCount;
    int encounteredPuzzleCount;
    int roomId;
    int[] memoProgress = new int[5];
    private boolean memoProgressChanged;
    int storyStage;
    int memoUpdateCount;
    int[] storyFlagBytes = new int[128];
    int[] itemFlags = new int[2];
    int[] eventFlagBytes = new int[512];
    int[] condition10FlagBytes = new int[32];
    int[] puzzleFlagBytes = new int[256];
    int[] puzzleRewardFlagBytes = new int[256];
    // Saved and reset to zero. No chapter reads it.
    int field_489;
    final StoreroomProgress storeroom = new StoreroomProgress();
    int[][] puzzleRecords = new int[256][10];
    private long playTimerOriginMillis = 0L;
    private long lastTimerUpdateMillis = 0L;
    public long elapsedPlayTimeMillis = 0L;

    /** Return the player name, or null before loading or resetting progress. */
    public final String getPlayerName() {
        return this.playerName;
    }

    public final void setPlayerName(String name) {
        this.playerName = name;
    }

    public final int getPicarats() {
        return this.picarats;
    }

    public final void setPicarats(int picarats) {
        this.picarats = picarats;
    }

    public final int getHintCoins() {
        return this.hintCoins;
    }

    public final void setHintCoins(int hintCoins) {
        this.hintCoins = hintCoins;
    }

    public final int getSolvedPuzzleCount() {
        return this.solvedPuzzleCount;
    }

    public final void setSolvedPuzzleCount(int count) {
        this.solvedPuzzleCount = count;
    }

    public final void setEncounteredPuzzleCount(int count) {
        this.encounteredPuzzleCount = count;
    }

    public final int getRoomId() {
        return this.roomId;
    }

    public final void setRoomId(int roomId) {
        this.roomId = roomId;
    }

    /**
     * Raise a memo's progress and set story flag 100 when it increases.
     *
     * Progress 1 means discovered and 2 means solved. The changed flag is
     * cleared first and set again only on an increase. Callers must supply
     * memo IDs 1 through 5. Negative IDs and IDs above six fall back to
     * memo 1. Zero and six throw.
     */
    public final void advanceMemoProgress(int memoId, int progress, GameCanvas game) {
        this.memoProgressChanged = false;
        if (memoId < 0 || this.memoProgress.length + 1 < memoId) {
            // Builds and discards "invalid memo number" as the original does.
            new StringBuffer().append("メモの番号が不正です :").append(memoId).toString();
            memoId = 1;
        }

        if (this.memoProgress[memoId - 1] < progress) {
            this.memoProgress[memoId - 1] = progress;
            this.memoProgressChanged = true;
            game.gameState.setStoryFlag(100);
        }
    }

    /**
     * Return progress for a one-based memo ID.
     *
     * Progress 0 means undiscovered, 1 discovered and 2 solved. Invalid IDs
     * behave as in {@link #advanceMemoProgress}.
     */
    public final int getMemoProgress(int memoId) {
        if (memoId < 0 || this.memoProgress.length + 1 < memoId) {
            // Builds and discards "invalid value when reading a memo".
            new StringBuffer().append("メモ取得時の値が不正です :").append(memoId).toString();
            memoId = 1;
        }

        return this.memoProgress[memoId - 1];
    }

    public final boolean hasMemoProgressChanged() {
        return this.memoProgressChanged;
    }

    public final void setMemoProgressChanged(boolean changed) {
        this.memoProgressChanged = changed;
    }

    public final void setPuzzleBasePicarats(int puzzleId, int picarats) {
        this.puzzleRecords[puzzleId][1] = picarats;
    }

    public final void setPuzzlePicaratReward(int puzzleId, int picarats) {
        this.puzzleRecords[puzzleId][0] = picarats;
    }

    public final void setPuzzleAnswerType(int puzzleId, int value) {
        this.puzzleRecords[puzzleId][2] = value;
    }

    public final void setPuzzleHintsUsed(int puzzleId, int count) {
        this.puzzleRecords[puzzleId][3] = count;
    }

    public final void setPuzzleMistakeCount(int puzzleId, int count) {
        this.puzzleRecords[puzzleId][4] = count;
    }

    public final void setPuzzleStatus(int puzzleId, int status) {
        this.puzzleRecords[puzzleId][5] = status;
    }

    /** Return the puzzle status: zero is unseen, one seen and two solved. */
    public final int getPuzzleStatus(int puzzleId) {
        return this.puzzleRecords[puzzleId][5];
    }

    public final void setPuzzleShownRewardIndex(int puzzleId, int value) {
        this.puzzleRecords[puzzleId][8] = value;
    }

    public final int getPuzzleShownRewardIndex(int puzzleId) {
        return this.puzzleRecords[puzzleId][8];
    }

    /** Record the pre-answer animation flag. Save files do not store it. */
    public final void setPuzzleAnimationShown(int puzzleId, int value) {
        this.puzzleRecords[puzzleId][9] = value;
    }

    public final int getPuzzleAnimationShown(int puzzleId) {
        return this.puzzleRecords[puzzleId][9];
    }

    /** Return the storeroom progress that this save owns. */
    public final StoreroomProgress getStoreroom() {
        return this.storeroom;
    }

    /** Resume counting from the saved play time. */
    public final void startPlayTimer() {
        this.playTimerOriginMillis = System.currentTimeMillis() - this.playTimeMillis;
    }

    /** Update saved play time while the elapsed total is at most 100 hours. */
    public final void updatePlayTime() {
        if (this.playTimerOriginMillis != 0L) {
            this.lastTimerUpdateMillis = System.currentTimeMillis();
            this.elapsedPlayTimeMillis = this.lastTimerUpdateMillis - this.playTimerOriginMillis;
            if (this.elapsedPlayTimeMillis <= 360000000L) {
                this.playTimeMillis = (int)this.elapsedPlayTimeMillis;
            }
        }
    }

    /**
     * Load a zero-based save slot and resume its play-time counter.
     *
     * A failed read terminates the application.
     */
    public void loadSlot(int slot) {
        int offset = SaveDataCodec.HEADER_BYTES + slot * SaveDataCodec.SLOT_BYTES;
        byte[] bytes = Scratchpad.read(offset, SaveDataCodec.SLOT_BYTES);
        if (bytes == null) {
            IApplication.getCurrentApp().terminate();
            return;
        }

        SaveDataCodec.decodeInto(this, bytes);
        startPlayTimer();
    }

    /** Write a zero-based slot. Throw if storage rejects the write. */
    public void saveSlot(int slot) {
        byte[] bytes = SaveDataCodec.encode(this);
        if (!Scratchpad.write(SaveDataCodec.HEADER_BYTES + slot * SaveDataCodec.SLOT_BYTES, bytes)) {
            throw new IllegalStateException("The save file could not be written.");
        }
    }

    /**
     * Reset player progress and puzzle records for a new game.
     *
     * The play time is not cleared. The timer restarts from its current
     * value. The captured progress arrays also keep their contents.
     */
    public void resetForNewGame() {
        // Default player name "きみ" (roughly "you").
        playerName = "きみ";
        picarats = 0;
        hintCoins = 10;
        solvedPuzzleCount = 0;
        encounteredPuzzleCount = 0;
        roomId = 1;
        Arrays.fill(memoProgress, 0);

        storeroom.reset();
        for (int[] record : puzzleRecords) {
            // Column nine is runtime state and is not reset with saved data.
            Arrays.fill(record, 0, 9, 0);
        }

        field_489 = 0;
        playTimerOriginMillis = 0L;
        lastTimerUpdateMillis = 0L;
        elapsedPlayTimeMillis = 0L;
        startPlayTimer();
    }

    /**
     * Take the story, event and puzzle progress of the game state.
     *
     * Call this before writing a slot. The arrays are shared, not copied.
     */
    public final void captureSceneState(GameCanvas game) {
        this.storyStage = game.gameState.getStoryStage();
        this.memoUpdateCount = game.gameState.getMemoUpdateCount();
        this.storyFlagBytes = game.gameState.getStoryFlagBytes();
        this.itemFlags = game.gameState.getItemFlags();
        this.eventFlagBytes = game.gameState.getEventFlagBytes();
        this.condition10FlagBytes = game.gameState.getCondition10FlagBytes();
        this.puzzleFlagBytes = game.gameState.getPuzzleFlagBytes();
        this.puzzleRewardFlagBytes = game.gameState.getPuzzleRewardFlagBytes();
    }

    public final int getStoryStage() {
        return this.storyStage;
    }

    public final int getMemoUpdateCount() {
        return this.memoUpdateCount;
    }

    public final int[] getStoryFlagBytes() {
        return this.storyFlagBytes;
    }

    public final int[] getItemFlags() {
        return this.itemFlags;
    }

    public final int[] getEventFlagBytes() {
        return this.eventFlagBytes;
    }

    public final int[] getCondition10FlagBytes() {
        return this.condition10FlagBytes;
    }

    public final int[] getPuzzleFlagBytes() {
        return this.puzzleFlagBytes;
    }

    public final int[] getPuzzleRewardFlagBytes() {
        return this.puzzleRewardFlagBytes;
    }

    /**
     * Keep the greater memo status in each shared header byte.
     *
     * Header bytes 5 to 9 hold one status per memo for all save slots.
     */
    public final void mergeMemoProgressIntoHeader() {
        byte[] sharedProgress = Scratchpad.read(5, memoProgress.length);
        for (int memo = 0; memo < memoProgress.length; memo++) {
            sharedProgress[memo] = (byte) Math.max(sharedProgress[memo], memoProgress[memo]);
        }

        Scratchpad.write(5, sharedProgress);
    }

    /** Replace memo progress with the shared header bytes 5 to 9. */
    public final void loadMemoProgressFromHeader() {
        byte[] sharedProgress = Scratchpad.read(5, memoProgress.length);
        for (int memo = 0; memo < memoProgress.length; memo++) {
            memoProgress[memo] = sharedProgress[memo] & 255;
        }
    }

    /** Return whether all five memo statuses are two. */
    public final boolean areAllMemosSolved() {
        for (int progress : memoProgress) {
            if (progress != 2) {
                return false;
            }
        }

        return true;
    }
}
