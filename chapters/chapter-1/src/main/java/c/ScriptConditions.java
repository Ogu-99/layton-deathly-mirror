package c;

import data.GameState;
import data.SaveData;

/**
 * Condition tests used by the script commands {@code if} and {@code elseif}.
 *
 * Each condition has a type byte and a signed 16-bit value. Unknown types
 * are false. Chapter 1 scripts only use types 5, 6, 7, 12 and 13.
 */
final class ScriptConditions {
    private ScriptConditions() {
    }

    /**
     * Evaluate one condition before any negation flag is applied.
     *
     * Type 13 consumes the room-entry flag when it is set. That is the only
     * condition with a side effect.
     */
    static boolean evaluate(int type, int value, GameState state, SaveData save) {
        switch (type) {
            case 0:
            case 1:
            case 2:
            case 3:
            case 4:
                // Types 0 to 4 compare the memo update count with the value.
                // They test equal, less, greater, at most and at least.
                return state.compareMemoUpdateCount(value, type);
            case 5:
                return hasPuzzleFlags(state, value, 1);
            case 6:
                return hasPuzzleFlags(state, value, 2);
            case 7:
                return state.isScriptContext(0);
            case 8:
                return state.isScriptContext(1);
            case 9:
                return save.getSolvedPuzzleCount() >= value;
            case 10:
                return state.hasCondition10Flag(value);
            case 11:
                return state.hasEventFlags(value, 2);
            case 12:
                return state.hasStoryFlag(value);
            case 13:
                return consumeRoomEntry(state);
            case 14:
                return state.isStoryStage(value);
            case 15:
                return hasPotPuzzleRowCountAtMost(state, value);
            case 16:
                return save.getRoomId() == value;
            default:
                return false;
        }
    }

    /**
     * Return whether the puzzle has any flag bit in the mask. Puzzle ID
     * zero selects the puzzle set by CQuestion.
     */
    private static boolean hasPuzzleFlags(GameState state, int puzzleId, int mask) {
        if (puzzleId == 0) {
            return state.currentPuzzleHasFlags(mask);
        }

        return state.hasPuzzleFlags(puzzleId, mask);
    }

    /** Return true once per room entry. The test clears the entry flag. */
    private static boolean consumeRoomEntry(GameState state) {
        boolean newEntry = state.isNewRoomEntry();
        if (newEntry) {
            state.setRoomEntryFlag(0);
        }

        return newEntry;
    }

    /**
     * Return whether the room's pot puzzle table has at most the given
     * number of rows. A missing table counts as zero rows.
     */
    private static boolean hasPotPuzzleRowCountAtMost(GameState state, int value) {
        String[][] rows = state.room.potPuzzleRows;
        if (rows == null) {
            return 0 <= value;
        }

        return rows.length <= value;
    }
}
