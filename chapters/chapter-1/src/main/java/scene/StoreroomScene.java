package scene;

import c.AudioPlayer;
import c.GameCanvas;
import c.GameScene;
import c.ImageSprite;
import c.RectangleNode;
import c.ResourceArchive;
import c.SceneGraph;
import com.nttdocomo.ui.Display;
import com.nttdocomo.ui.Graphics;

/**
 * The storeroom light puzzle opened from the bag menu.
 *
 * The player places parts from a tray on a grid so that a light beam
 * reaches a broken bulb. Mirror pieces turn the beam. A floorboard covers
 * a hole so that a mirror can stand there. The hammer breaks one wall.
 * When the light reaches the bulb the dark room brightens and event 256
 * plays. Jennifer's diary then shows and stays readable from a button.
 *
 * Leaving saves the grid and the unplaced parts. A reset restores the
 * map file's grid and every collected part.
 */
public final class StoreroomScene implements GameScene {
    static final int STATE_FADE_IN = 0;
    static final int STATE_BOARD = 1;
    static final int STATE_TRAY = 2;
    static final int STATE_RESET_DIALOG = 3;
    static final int STATE_DIARY = 5;
    static final int STATE_HAMMER = 6;
    static final int STATE_TUTORIAL = 10;
    static final int STATE_EXIT = 99;
    // The save's storeroom result after the light reaches the bulb.
    static final int SOLVED = 3;
    private static final int EXIT_TO_BAG = 0;
    private static final int EXIT_TO_EVENT = 1;

    // Key masks for GameCanvas.wasKeyPressed.
    static final int UP_KEY = 1 << Display.KEY_UP;
    static final int DOWN_KEY = 1 << Display.KEY_DOWN;
    static final int LEFT_KEY = 1 << Display.KEY_LEFT;
    static final int RIGHT_KEY = 1 << Display.KEY_RIGHT;
    static final int SELECT_KEY = 1 << Display.KEY_SELECT;
    static final int RESET_KEY = 1 << Display.KEY_1;
    static final int BACK_KEY = 1 << Display.KEY_2;
    static final int DIARY_KEY = 1 << Display.KEY_5;
    static final String CURSOR_SOUND = "se_018.mld";
    static final String CONFIRM_SOUND = "se_011.mld";
    static final String CANCEL_SOUND = "se_004.mld";

    private static final StoreroomScene INSTANCE = new StoreroomScene();

    final StoreroomBoard board = new StoreroomBoard();
    final StoreroomBeam beam = new StoreroomBeam();
    final StoreroomParts parts = new StoreroomParts();
    final StoreroomView view = new StoreroomView();
    final StoreroomCursor cursor = new StoreroomCursor();
    final StoreroomPieces pieces = new StoreroomPieces(board, view);
    final StoreroomTray tray = new StoreroomTray(this);
    final StoreroomPartMoves partMoves = new StoreroomPartMoves(this);
    final StoreroomBoardInput input = new StoreroomBoardInput(this);
    final StoreroomHammer hammer = new StoreroomHammer(this);
    final StoreroomResetDialog resetDialog = new StoreroomResetDialog(this);
    ResourceArchive resources;
    int solvedState;
    private int state;
    private int previousState;
    private int exitDestination;
    private int tutorialPage;
    // Set when the room is solved. The diary then opens on the next visit.
    // The flag is not saved.
    private boolean diaryPending = false;
    private int darknessAlpha;
    private int darknessGray;

    private StoreroomScene() {
    }

    /** Return the shared storeroom scene. */
    public static StoreroomScene getInstance() {
        return INSTANCE;
    }

    static void playSound(String name) {
        AudioPlayer.play(1, GameCanvas.commonResources.sound(name), 100, 0);
    }

    boolean isSolved() {
        return solvedState == SOLVED;
    }

    void setState(int nextState) {
        previousState = state;
        state = nextState;
    }

    /**
     * Load the map and saved progress, then build the room.
     *
     * The first visit shows the tutorial. The visit after solving the room
     * shows the diary. A resource failure goes straight to the exit state.
     */
    @Override
    public final void enter(GameCanvas game) {
        SceneGraph sceneGraph = game.sceneGraph;
        resources = new ResourceArchive();
        game.setBackground(Graphics.getColorOfRGB(0, 0, 0));
        setState(STATE_FADE_IN);
        String[] resourceNames = new String[]{
            "bg_monooki.jpg",
            "btn_partselect.gif",
            "btn_reset.gif",
            "p_kabe.gif",
            "p_kagami.gif",
            "p_ana.gif",
            "p_yuka.gif",
            "p_hammer.gif",
            "p_lamp0.gif",
            "p_lamp1.gif",
            "p_ana_small.gif",
            "font_jennifer.gif",
            "btn_jennifer.gif",
            "bg_hanyou.jpg",
            "monooki.dat",
            "tuto1.gif",
            "tuto2.gif"
        };
        resetForVisit();
        if (!resources.load(resourceNames)) {
            setState(STATE_EXIT);
            return;
        }

        board.mapText = new String(resources.data("monooki.dat"));
        solvedState = game.saveData.getStoreroom().getSolvedState();
        // A solved room starts lit. Its extra diary-only pass is redundant
        // because the full pass below reads the diary text too.
        if (solvedState == SOLVED) {
            board.load(game, board.mapText, true, beam);
            darknessAlpha = 0;
        }

        board.load(game, board.mapText, false, beam);
        StoreroomViewBuilder.build(this, game, sceneGraph);
        showFirstScreen(game);
        beam.restart();
        sceneGraph.startFade(1);
    }

    private void resetForVisit() {
        tutorialPage = 0;
        resetDialog.reset();
        darknessAlpha = 64;
        darknessGray = 0;
        exitDestination = EXIT_TO_BAG;
        beam.resetForVisit();
        hammer.reset();
        input.reset();
        partMoves.reset();
        tray.reset();
        cursor.reset();
        board.cells = new int[9][11];
    }

    private void showFirstScreen(GameCanvas game) {
        if (game.saveData.getStoreroom().getIntroPending() == 1) {
            view.tutorialNodes[0].setVisible(true);
            view.tutorialNodes[2].setVisible(true);
            setState(STATE_TUTORIAL);
            game.saveData.getStoreroom().clearIntroPending();
        } else if (diaryPending) {
            setState(STATE_DIARY);
            view.showDiary(board.diaryText);
        } else {
            tray.hideParts();
            tray.refreshParts(resources);
            tray.layoutParts();
        }
    }

    /** Create the overlay with the current darkness. Alpha zero is lit. */
    RectangleNode createDarknessOverlay() {
        return RectangleNode.create(240, 192, 1, darknessGray, darknessGray, darknessGray, darknessAlpha);
    }

    /** Update the current state. Always request a redraw. */
    @Override
    public final boolean update(GameCanvas game) {
        SceneGraph sceneGraph = game.sceneGraph;
        switch (state) {
            case STATE_FADE_IN:
                if (sceneGraph.fadeState == 0) {
                    setState(STATE_BOARD);
                }
                break;
            case STATE_BOARD:
                input.update(game, sceneGraph);
                break;
            case STATE_TRAY:
                tray.update(game, sceneGraph);
                break;
            case STATE_RESET_DIALOG:
                resetDialog.update(game);
                break;
            case STATE_DIARY:
                updateDiary(game, sceneGraph);
                break;
            case STATE_HAMMER:
                hammer.update(game, sceneGraph);
                break;
            case STATE_TUTORIAL:
                updateTutorial(game, sceneGraph);
                break;
            case STATE_EXIT:
                updateExit(game, sceneGraph);
        }

        return true;
    }

    private void updateDiary(GameCanvas game, SceneGraph sceneGraph) {
        if (sceneGraph.fadeState == 2) {
            tray.hideParts();
            view.showDiary(board.diaryText);
            sceneGraph.startFade(1);
            view.trayLeftArrow.setVisible(false);
            view.trayRightArrow.setVisible(false);
        }

        if (sceneGraph.fadeState == 0 && (game.wasKeyPressed(SELECT_KEY) || game.wasKeyPressed(BACK_KEY))) {
            playSound(CANCEL_SOUND);
            diaryPending = false;
            sceneGraph.startFade(0);
            view.diaryBackButton.setPosition(view.diaryBackButton.x + 2, view.diaryBackButton.y + 2);
            ImageSprite pressedButton = view.diaryBackButtonPressed;
            pressedButton.setPosition(pressedButton.x + 2, pressedButton.y + 2);
            view.setJenniferButtonPressed(false, cursor);
            if (previousState == STATE_TRAY) {
                setState(STATE_TRAY);
            } else {
                setState(STATE_BOARD);
            }
        }
    }

    private void updateTutorial(GameCanvas game, SceneGraph sceneGraph) {
        if (sceneGraph.fadeState == 0 && game.wasKeyPressed(SELECT_KEY)) {
            tutorialPage++;
            if (tutorialPage == 1) {
                view.tutorialNodes[0].setVisible(false);
                view.tutorialNodes[1].setVisible(true);
                playSound(CONFIRM_SOUND);
            } else if (tutorialPage == 2) {
                sceneGraph.startFade(0);
                playSound(CONFIRM_SOUND);
            }
        }

        if (sceneGraph.fadeState == 2) {
            view.tutorialNodes[1].setVisible(false);
            view.tutorialNodes[2].setVisible(false);
            setState(STATE_BOARD);
            tray.hideParts();
            tray.refreshParts(resources);
            tray.layoutParts();
        }
    }

    private void updateExit(GameCanvas game, SceneGraph sceneGraph) {
        if (sceneGraph.fadeState != 2) {
            return;
        }

        switch (exitDestination) {
            case EXIT_TO_BAG:
                game.queueScene(BagMenuScene.getInstance());
                break;
            case EXIT_TO_EVENT:
                game.gameState.setCurrentEventId(256);
                game.queueScene(EventScene.getInstance());
                break;
            default:
                game.queueScene(BagMenuScene.getInstance());
        }
    }

    /** Fade out to the diary and draw its button pressed. */
    void openDiary(SceneGraph sceneGraph) {
        setState(STATE_DIARY);
        sceneGraph.startFade(0);
        view.setJenniferButtonPressed(true, cursor);
    }

    /**
     * Brighten the room by one step after the light reaches the bulb.
     *
     * Each call lowers the overlay alpha by 2 and raises its gray by 25.
     * In an unsolved room the first call also plays the confirm sound and
     * locks input. The call that brings the alpha to zero solves the room
     * and returns true. The exit then leads to event 256. Callers apply the
     * new values with {@link #applyDarkness} after every call.
     */
    boolean brightenRoom() {
        if (!isSolved() && !input.inputLocked) {
            playSound(CONFIRM_SOUND);
            input.inputLocked = true;
        }

        darknessAlpha -= 2;
        darknessGray += 25;
        if (darknessGray > 255) {
            darknessGray = 255;
        }

        if (darknessAlpha <= 0) {
            darknessAlpha = 0;
            if (!isSolved()) {
                exitDestination = EXIT_TO_EVENT;
                diaryPending = true;
                solvedState = SOLVED;
                return true;
            }
        }

        return false;
    }

    /** Copy the current gray and alpha to the overlay node. */
    void applyDarkness() {
        view.darknessOverlay.setColor(darknessGray, darknessGray, darknessGray, darknessAlpha);
    }

    /**
     * Advance the beam and refresh the lamp, cursors and focus.
     *
     * The grid, tray and hammer states call this once per shown update.
     */
    void updateBoardDisplay() {
        int turnDirection = beam.stepHead(board);
        if (board.cellIs(StoreroomBoard.CELL_BULB, beam.headRow, beam.headColumn)) {
            beam.goalReached = true;
            view.litLamp.setVisible(true);
        } else {
            view.litLamp.setVisible(false);
        }

        beam.stretchSegment();
        cursor.updateArrow(view, partMoves.isHoldingPart());
        beam.flickerEdges();
        view.showFocus(cursor);
        if (state == STATE_TRAY) {
            cursor.selectTopBarButton(0);
            view.boardCursor.setVisible(false);
        }

        view.showJenniferFocus(cursor.jenniferButtonPressed, cursor);
        if (turnDirection > -1) {
            beam.addSegment();
            beam.direction = turnDirection;
        }

        // Every call requests garbage collection.
        System.gc();
    }

    /** Save the grid, parts and result, then release every node. */
    @Override
    public final void leave(GameCanvas game) {
        // After a failed load this saves the empty grid from resetForVisit.
        parts.save(game.saveData);
        board.saveCells(game.saveData);
        // Bag menu entry state: 2 is visited and unsolved. 3 is solved.
        if (!isSolved()) {
            game.saveData.getStoreroom().setMenuState(2);
        } else {
            game.saveData.getStoreroom().setMenuState(3);
            game.saveData.getStoreroom().setSolvedState(3);
        }

        // If the first visit failed to load, the tray sprite array is null.
        // This call then throws before the other nodes are released.
        tray.releasePartSprites();
        pieces.release();
        view.releaseResetNodes();
        beam.releaseStrokes();
        view.releaseNamedNodes(beam);
        view.releaseTutorial();

        try {
            resources.release();
        } catch (Exception ignored) {
            // The original ignores release failures.
        }

        parts.available = null;
        board.mapText = "";
    }
}
