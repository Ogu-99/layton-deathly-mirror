package scene;

import c.GameCanvas;
import data.GameState;
import data.SaveData;

/**
 * Progress of the puzzle on screen and its persistent bookkeeping.
 *
 * The values are static and describe one puzzle at a time. PuzzleScene
 * restores them on entry and saves them when the player leaves.
 *
 * GameState keeps one flag byte per puzzle. The mask 1 marks an
 * encountered puzzle and the mask 2 a solved one. The masks 8, 16 and 32
 * count used hints. The masks 64 and 128 count mistakes. The puzzle reward
 * flag table stores the shown reward index with the masks 64 and 128.
 */
final class PuzzleProgress {
    private static final int SOLVED_FLAG = 2;
    private static final int FIRST_HINT_FLAG = 8;
    private static final int SECOND_HINT_FLAG = 16;
    private static final int THIRD_HINT_FLAG = 32;
    private static final int FIRST_MISTAKE_FLAG = 64;
    private static final int SECOND_MISTAKE_FLAG = 128;

    /** The encountered and solved totals count puzzle IDs 1 through 135. */
    private static final int LAST_COUNTED_PUZZLE = 135;

    static int puzzleId;
    /** Always true after restore. Saving then records at least "seen". */
    static boolean puzzleSeen;
    static boolean puzzleSolved;
    /** Hints unlocked so far, from zero to three. */
    static int hintsUsed;
    /** Wrong answers so far. It selects the current picarat reward. */
    static int mistakeCount;
    /**
     * The mistake count whose reward the player last confirmed on the
     * picarat page. The page counts down from that reward.
     */
    static int shownRewardIndex;
    /** One after the pre-answer animation has played, otherwise zero. */
    static int preAnswerAnimationShown;

    private PuzzleProgress() {
    }

    /** Return the puzzle ID padded with zeros to at least three digits. */
    static String formattedPuzzleId() {
        String number = Integer.toString(puzzleId);
        while (number.length() < 3) {
            number = "0" + number;
        }

        return number;
    }

    /**
     * Load the progress of one puzzle from game state and save data.
     *
     * A puzzle that the save data records as solved also receives the
     * solved flag in game state.
     */
    static void restore(GameCanvas canvas, int puzzleId) {
        GameState state = canvas.gameState;
        puzzleSeen = true;
        puzzleSolved = state.hasPuzzleFlags(puzzleId, SOLVED_FLAG);
        hintsUsed = 0;
        if (state.hasPuzzleFlags(puzzleId, FIRST_HINT_FLAG)) {
            hintsUsed++;
        }

        if (state.hasPuzzleFlags(puzzleId, SECOND_HINT_FLAG)) {
            hintsUsed++;
        }

        if (state.hasPuzzleFlags(puzzleId, THIRD_HINT_FLAG)) {
            hintsUsed++;
        }

        mistakeCount = 0;
        if (state.hasPuzzleFlags(puzzleId, FIRST_MISTAKE_FLAG)) {
            mistakeCount++;
        }

        if (state.hasPuzzleFlags(puzzleId, SECOND_MISTAKE_FLAG)) {
            mistakeCount++;
        }

        shownRewardIndex = canvas.saveData.getPuzzleShownRewardIndex(puzzleId);
        preAnswerAnimationShown = canvas.saveData.getPuzzleAnimationShown(puzzleId);
        if (canvas.saveData.getPuzzleStatus(puzzleId) == 2) {
            puzzleSolved = true;
            state.addPuzzleFlags(puzzleId, SOLVED_FLAG);
        }
    }

    /**
     * Write the current puzzle's flags and record, then recount puzzles.
     *
     * The record stops changing once the save data marks the puzzle as
     * solved. Flags only gain bits. A seen or solved puzzle also advances
     * the memo progress.
     */
    static void save(GameCanvas canvas, PuzzleScene scene) {
        saveFlags(canvas.gameState);
        SaveData saveData = canvas.saveData;
        if (saveData.getPuzzleStatus(puzzleId) != 2) {
            saveData.setPuzzleBasePicarats(puzzleId, scene.picaratRewards[0]);
            saveData.setPuzzlePicaratReward(puzzleId, scene.currentPicaratReward());

            // The puzzle archive numbers answer types from one.
            saveData.setPuzzleAnswerType(puzzleId, scene.puzzleArchive.answerType - 1);
            saveData.setPuzzleHintsUsed(puzzleId, hintsUsed);
            saveData.setPuzzleMistakeCount(puzzleId, mistakeCount);
            saveData.setPuzzleShownRewardIndex(puzzleId, shownRewardIndex);
            saveData.setPuzzleAnimationShown(puzzleId, preAnswerAnimationShown);
            if (puzzleSeen) {
                saveData.setPuzzleStatus(puzzleId, 1);
            }

            if (puzzleSolved) {
                saveData.setPuzzleStatus(puzzleId, 2);
            }
        }

        int status = saveData.getPuzzleStatus(puzzleId);
        if (status == 1 || status == 2) {
            saveData.advanceMemoProgress(puzzleId, status, canvas);
            saveData.mergeMemoProgressIntoHeader();
        }

        countPuzzles(saveData);
    }

    private static void saveFlags(GameState state) {
        if (puzzleSolved) {
            state.addPuzzleFlags(puzzleId, SOLVED_FLAG);
        }

        if (hintsUsed >= 1) {
            state.addPuzzleFlags(puzzleId, FIRST_HINT_FLAG);
        }

        if (hintsUsed >= 2) {
            state.addPuzzleFlags(puzzleId, SECOND_HINT_FLAG);
        }

        if (hintsUsed >= 3) {
            state.addPuzzleFlags(puzzleId, THIRD_HINT_FLAG);
        }

        if (mistakeCount >= 1) {
            state.addPuzzleFlags(puzzleId, FIRST_MISTAKE_FLAG);
        }

        if (mistakeCount >= 2) {
            state.addPuzzleFlags(puzzleId, SECOND_MISTAKE_FLAG);
        }

        if (shownRewardIndex >= 1) {
            state.addPuzzleRewardFlags(puzzleId, FIRST_MISTAKE_FLAG);
        }

        if (shownRewardIndex >= 2) {
            state.addPuzzleRewardFlags(puzzleId, SECOND_MISTAKE_FLAG);
        }
    }

    /** Store how many saved puzzles were encountered and solved. */
    private static void countPuzzles(SaveData saveData) {
        int encountered = 0;
        int solved = 0;
        for (int id = 1; id <= LAST_COUNTED_PUZZLE; id++) {
            if (saveData.getPuzzleStatus(id) != 0) {
                encountered++;
                if (saveData.getPuzzleStatus(id) == 2) {
                    solved++;
                }
            }
        }

        saveData.setEncounteredPuzzleCount(encountered);
        saveData.setSolvedPuzzleCount(solved);
    }
}
