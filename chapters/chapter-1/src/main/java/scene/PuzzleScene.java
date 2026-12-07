package scene;

import c.AudioPlayer;
import c.GameCanvas;
import c.GameScene;
import c.MarkupText;
import c.SceneGraph;
import com.nttdocomo.ui.Image;
import com.nttdocomo.ui.MediaSound;
import nazo.PuzzleItemGroup;
import nazo.PuzzleArchive;

/**
 * The common puzzle screen around one answer mechanism.
 *
 * The scene shows the introduction, the puzzle menu, hints, judgment and
 * rewards. A subclass supplies the answer controls through the abstract
 * methods. Package helpers implement the individual screens. The game
 * loop thread owns all of this state.
 *
 * The layout tables are static and shared by every puzzle. A type 1
 * "layout" object in any archive overwrites them.
 */
public abstract class PuzzleScene implements GameScene {
    /** DoJa key bit for the select key. It confirms menus and pages. */
    static final int SELECT_KEY = 1048576;

    // SceneGraph.fadeState values and startFade directions.
    static final int FADE_IDLE = 0;
    static final int FADE_DARKENING = 1;
    static final int FADE_BLACK = 2;
    static final int FADE_LIGHTENING = 3;
    static final int TO_BLACK = 0;
    static final int FROM_BLACK = 1;

    // Indices into sounds. Entries 11 through 28 are judge voices.
    static final int SOUND_MUSIC = 0;
    static final int SOUND_CONFIRM = 1;
    static final int SOUND_CANCEL = 2;
    static final int SOUND_PICARAT_COUNT = 3;
    static final int SOUND_JUDGMENT = 4;
    static final int SOUND_CORRECT = 5;
    static final int SOUND_INCORRECT = 6;
    static final int SOUND_CURSOR = 8;
    static final int SOUND_PUZZLE_START = 9;
    static final int SOUND_HINT_UNLOCK = 29;
    static final int SOUND_COUNT = 30;

    // Update phases. Nothing sets phase 7. It uses the default branch.
    static final int PHASE_INTRO = 0;
    static final int PHASE_MENU = 1;
    static final int PHASE_ANSWER = 2;
    static final int PHASE_GIVE_UP = 3;
    static final int PHASE_JUDGMENT_START = 4;
    static final int PHASE_JUDGMENT = 5;
    static final int PHASE_SOLVED_MENU = 6;
    static final int PHASE_RETRY_MENU = 8;
    static final int PHASE_RETRY = 9;
    static final int PHASE_EXIT = 10;
    static final int PHASE_HINTS = 11;
    static final int PHASE_HINT_UNLOCK = 12;
    static final int PHASE_PRE_ANSWER_ANIMATION = 13;

    /** Puzzle area width in pixels. A type 1 layout object replaces it. */
    public static int puzzleWidth = 320;
    /** Puzzle area height in pixels. A type 1 layout object replaces it. */
    public static int puzzleHeight = 240;
    /** Left edge of the puzzle area. Entering centers it in 240 pixels. */
    public static int puzzleLeft = 120 - puzzleWidth / 2;
    /** Top edge of the puzzle area. Entering centers it in 240 pixels. */
    public static int puzzleTop = 120 - puzzleHeight / 2;
    /** Type of the last layout object read. Only type 1 carries tables. */
    public static int layoutMode = 0;

    /**
     * Label positions as {x, y} pixels inside the puzzle area.
     *
     * Rows 0 and 1 place the give-up title and number. Rows 2 and 3 belong
     * to the title card. Rows 4 through 6 place the picarat page numbers.
     * Rows 7 through 10 belong to the question page. Rows 11 and 12 place
     * the earned-picarat numbers. Rows 13 through 15 belong to the answer
     * explanation and row 16 to the incorrect-answer text.
     */
    public static int[][] labelPositions = new int[][]{
        {214, 67}, {45, 67}, {148, 65}, {160, 140}, {153, 68}, {248, 95}, {245, 212}, {10, 38}, {66, 7},
        {120, 6}, {314, 6}, {193, 47}, {244, 155}, {10, 38}, {66, 7}, {314, 6}, {10, 38}
    };

    /**
     * Digit sheet metrics per font row. The values are glyph width in
     * pixels, glyph height in pixels, glyphs per sheet row and the extra
     * gap in pixels. PuzzleAssets names the six rows.
     */
    public static int[][] digitFonts = new int[][]{
        {32, 62, 10, 8}, {44, 75, 10, 4}, {29, 48, 10, 0}, {9, 18, 10, 0}, {11, 20, 10, 0}, {34, 58, 10, 0}
    };

    /** Two values read from the common layout. Chapter 1 never uses them. */
    public static int[] unusedLayoutValues = new int[]{0, 0};

    /** Hint screen positions and source rectangles. HintPanels names them. */
    public static int[] hintLayout = new int[]{
        0, 0, 8, 14, 8, 0, 8, 14, 16, 0, 8, 14, 0, -20, 70, 48, 5, 10, 40, 210, 111, 20, 20, 247, -20, 35, 7, 275, 7,
        210, 101
    };

    /**
     * Where the scene goes after the player leaves the puzzle. One and two
     * queue nothing. Any other value queues the event scene. The only
     * chapter 1 caller passes zero. The field is static. The last scene to
     * store a value therefore decides for every puzzle scene.
     */
    private static int exitMode;

    /** Selection cursor image from the common resources. It is not owned. */
    protected Image cursorImage;
    /** The puzzle's own archive. Its first int is the puzzle ID. */
    public PuzzleArchive puzzleArchive;
    /** The archive shared by all puzzles: screens, images and sounds. */
    PuzzleArchive commonArchive;
    /** Sounds addressed by the SOUND_ indices. Null entries are silent. */
    protected MediaSound[] sounds;

    final PuzzleAssets assets = new PuzzleAssets();
    final PuzzleObjects objects = new PuzzleObjects();
    final PuzzleSetup setup = new PuzzleSetup(this);
    final PuzzleIntro intro = new PuzzleIntro(this);
    final PuzzleMenus menus = new PuzzleMenus(this);
    final PuzzleAnswering answering = new PuzzleAnswering(this);
    final PuzzleHints hints = new PuzzleHints(this);
    final PuzzleJudgment judgment = new PuzzleJudgment(this);

    int phase;
    /** The phase before the latest setPhase call. Chapter 1 never reads it. */
    int previousPhase;
    /** While set, updates wait for the fade-out to reach black. */
    boolean waitingForBlack;
    /** Hint coins the player holds. Leaving the puzzle saves the count. */
    int hintCoins;
    /** Picarat total before this puzzle's reward. */
    int previousPicarats;
    /** Reward for each mistake count. Index zero is the full reward. */
    int[] picaratRewards;
    /** Current value of the picarat page or earned page count animation. */
    int animatedPicarats;
    /** Play the confirm sound when the player next closes a text page. */
    boolean confirmSoundPending;
    /** Updates before answering starts. Minus one keeps the menu active. */
    int answerStartDelay;

    // PuzzleItemGroup screens. Reset rewinds and hides a screen. Show makes
    // it visible in front of the other nodes.
    PuzzleItemGroup puzzleMenu;
    PuzzleItemGroup answerMenu;
    PuzzleItemGroup solvedMenu;
    PuzzleItemGroup retryMenu;
    PuzzleItemGroup giveUpConfirmation;
    PuzzleItemGroup hintUnlockConfirmation;

    /** Question text, correct explanation and incorrect-answer text. */
    MarkupText[] pageTexts = new MarkupText[3];

    /** Attach the puzzle controls to the shared scene graph. */
    abstract void attachPuzzle(SceneGraph graph);

    /** Prepare the controls when the player starts answering. */
    abstract void beginAnswer();

    /** Reset the puzzle-specific answer state. */
    abstract void resetAnswer();

    /** Hide puzzle controls while the common UI is active. */
    abstract void hidePuzzle();

    /** Restore the puzzle controls after the common UI closes. */
    abstract void showPuzzle();

    /** Detach puzzle controls and release their owned resources. */
    abstract void releasePuzzle();

    /**
     * Read the answer definition from the first objects. Return how many
     * objects it used. PuzzleObjects takes the rest.
     */
    abstract int loadPuzzleObjects(GameCanvas canvas, Object[] objects);

    /** Advance puzzle input while the answer controls are active. */
    abstract void updateAnswer(GameCanvas canvas);

    protected PuzzleScene() {
    }

    /**
     * Poll the answer menu's shortcut keys while the player answers.
     *
     * Return "answer" or "reset" for a new press. A return press reports
     * "pre_return" at once and for five more updates. The next call shows
     * the puzzle menu again and returns "return". Return an empty string
     * when nothing happened.
     */
    protected final String pollAnswerMenu(GameCanvas canvas) {
        return answering.pollAnswerMenu(canvas);
    }

    /** Start judgment of a submitted answer. The controls stay attached. */
    protected final void judgeAnswer(GameCanvas canvas, boolean correct) {
        judgment.start(canvas, correct);
    }

    /**
     * Move the cursor or confirm a button with the select key.
     *
     * Return the confirmed button's result, or an empty string. The cursor
     * wraps only in an image-page menu. Movement plays the cursor sound.
     */
    protected final String selectFromMenu(GameCanvas canvas, PuzzleItemGroup menu) {
        String choice = "";
        if (canvas.wasKeyPressed(SELECT_KEY)) {
            choice = menu.chooseHighlighted();
        } else if (menu.moveSelection(canvas)) {
            AudioPlayer.play(1, sounds[SOUND_CURSOR], 100);
        }

        menu.update();
        return choice;
    }

    /**
     * Return the result of a visible button whose shortcut key was pressed.
     * Return an empty string otherwise.
     */
    static String pollShortcutKey(GameCanvas canvas, PuzzleItemGroup menu) {
        String choice = menu.selectByShortcut(canvas.getPressedKeys());

        // The original compares references. A result read from the archive
        // is never the interned empty string, even when it is empty.
        if (choice != "") {
            menu.update();
        }

        return choice;
    }

    /**
     * Store both archives and the static exit mode. The scene owns the
     * archives and releases them in leave. Exit modes 1 and 2 queue no
     * scene after the puzzle. Other values queue the event scene.
     */
    public final void setPuzzleArchives(PuzzleArchive common, PuzzleArchive puzzle, int exitMode) {
        this.commonArchive = common;
        this.puzzleArchive = puzzle;
        PuzzleScene.exitMode = exitMode;
    }

    @Override
    public final void enter(GameCanvas canvas) {
        SceneGraph graph = canvas.sceneGraph;
        PuzzleProgress.puzzleId = puzzleArchive.intValues[0];
        PuzzleProgress.restore(canvas, PuzzleProgress.puzzleId);
        hintCoins = canvas.saveData.getHintCoins();
        previousPicarats = canvas.saveData.getPicarats();
        canvas.gameState.addPuzzleFlags(PuzzleProgress.puzzleId, 1);
        puzzleLeft = (240 - puzzleWidth) / 2;
        puzzleTop = (240 - puzzleHeight) / 2;
        setup.load();

        int consumed = loadPuzzleObjects(canvas, puzzleArchive.objects);
        objects.collect(puzzleArchive, consumed);
        setup.attachScreens(graph);

        // Result pages create their texts before the question page does.
        judgment.build(graph);
        intro.build(graph);
        restartPuzzle(canvas);
        canvas.gameState.setScriptContext(1);
        animatedPicarats = picaratRewards[PuzzleProgress.shownRewardIndex];
    }

    @Override
    public final void leave(GameCanvas canvas) {
        picaratRewards = null;
        assets.clearTexts();
        intro.release();
        releasePuzzle();
        setup.releaseScreens();
        assets.disposeImages();
        cursorImage = null;
        judgment.releaseTimers();
        setup.releaseSounds();
    }

    @Override
    public final boolean update(GameCanvas canvas) {
        judgment.advanceClock();
        if (waitingForBlack) {
            if (canvas.sceneGraph.fadeState != FADE_BLACK) {
                return true;
            }

            waitingForBlack = false;
        }

        switch (phase) {
            case PHASE_INTRO -> intro.update(canvas);
            case PHASE_MENU -> menus.updatePuzzleMenu(canvas);
            case PHASE_ANSWER -> answering.update(canvas);
            case PHASE_GIVE_UP -> menus.updateGiveUp(canvas);
            case PHASE_JUDGMENT_START -> judgment.updateStart(canvas);
            case PHASE_JUDGMENT -> judgment.update(canvas);
            case PHASE_SOLVED_MENU -> menus.updateSolvedMenu(canvas);
            case PHASE_RETRY_MENU -> menus.updateRetryMenu(canvas);
            case PHASE_RETRY -> {
                retryMenu.hide();
                restartPuzzle(canvas);
            }
            case PHASE_EXIT -> updateExit(canvas);
            case PHASE_HINTS -> hints.updateScreen(canvas);
            case PHASE_HINT_UNLOCK -> hints.updateUnlock(canvas);
            case PHASE_PRE_ANSWER_ANIMATION -> answering.updatePreAnswerAnimation(canvas);
            default -> updateUnusedPhase(canvas);
        }

        return true;
    }

    /** Return the update phase. Subclasses compare it with PHASE_ values. */
    public final int getPhase() {
        return phase;
    }

    /** Return the reward for the current mistake count. */
    public final int currentPicaratReward() {
        return picaratRewards[PuzzleProgress.mistakeCount];
    }

    void setPhase(int newPhase) {
        previousPhase = phase;
        phase = newPhase;
    }

    /** Reset all screens and show the introduction from the title card. */
    void restartPuzzle(GameCanvas canvas) {
        intro.pages.reset();
        puzzleMenu.reset();
        giveUpConfirmation.reset();
        answerMenu.reset();
        resetAnswer();
        hidePuzzle();
        judgment.sequences[PuzzleJudgment.CORRECT].reset();
        solvedMenu.reset();
        judgment.sequences[PuzzleJudgment.INCORRECT].reset();
        retryMenu.reset();
        objects.reset();
        pageTexts[0].resetPage();
        pageTexts[1].resetPage();
        pageTexts[2].resetPage();
        hints.resetScreen();
        if (objects.preAnswerAnimation != null) {
            objects.preAnswerAnimation.reset();
        }

        intro.pages.show();
        setPhase(PHASE_INTRO);
        AudioPlayer.stop(0);
        AudioPlayer.play(1, sounds[SOUND_PUZZLE_START], 100);
        confirmSoundPending = false;
        intro.musicPendingOnQuestion = PuzzleProgress.puzzleSolved;
        canvas.method_350(3);
    }

    /** After the closing music fade, stop audio and queue the next scene. */
    private void updateExit(GameCanvas canvas) {
        if (AudioPlayer.advanceVolumeFade(0) != 2) {
            return;
        }

        try {
            AudioPlayer.stopAll();
            if (exitMode != 1 && exitMode != 2) {
                canvas.queueScene(EventScene.getInstance());
            }
        } catch (Exception ignored) {
            // The original ignores failures while leaving the puzzle.
        }
    }

    /** No code sets this phase. Select restarts the puzzle. */
    private void updateUnusedPhase(GameCanvas canvas) {
        if (!canvas.wasKeyPressed(SELECT_KEY)) {
            return;
        }

        if (judgment.result != PuzzleJudgment.CORRECT) {
            animatedPicarats = currentPicaratReward();
        }

        restartPuzzle(canvas);
    }
}
