package scene;

import static scene.PuzzleScene.FADE_BLACK;
import static scene.PuzzleScene.FADE_DARKENING;
import static scene.PuzzleScene.FROM_BLACK;
import static scene.PuzzleScene.PHASE_HINTS;
import static scene.PuzzleScene.PHASE_HINT_UNLOCK;
import static scene.PuzzleScene.PHASE_MENU;
import static scene.PuzzleScene.SELECT_KEY;
import static scene.PuzzleScene.SOUND_CANCEL;
import static scene.PuzzleScene.SOUND_CURSOR;
import static scene.PuzzleScene.SOUND_HINT_UNLOCK;
import static scene.PuzzleScene.TO_BLACK;

import c.AudioPlayer;
import c.GameCanvas;
import c.ImageSprite;
import c.SceneGraph;
import com.nttdocomo.ui.Graphics;
import com.nttdocomo.ui.Image;
import nazo.PuzzleItemGroup;
import nazo.PuzzleItem;

/**
 * The hint screen, hint unlocking and the used-hint stars.
 *
 * The screen has one tab per hint. Each tab button shows a whole panel.
 * Unlocked hints show their text. The next hint shows a lock panel and
 * costs one hint coin. Without coins it shows a "no hint coins" panel.
 * A solved puzzle shows all three hints. HintPanels builds the panels.
 */
final class PuzzleHints {
    /**
     * Starting value of the blink counter. Blinking starts at 50. Each cycle
     * therefore waits 300 puzzle menu updates.
     */
    private static final int BLINK_COUNTER_START = -250;

    private final PuzzleScene scene;

    /** The open hint screen, or null. */
    private PuzzleItemGroup screen;
    /**
     * Phase of the menu that opened the hint screen. When it is the puzzle
     * menu, "ret" returns there. Otherwise "ret" restarts the puzzle.
     */
    private int returnPhase;
    /** Stars indexed by hint, then by hint button state. */
    private ImageSprite[][] markers;
    private int blinkFrames = BLINK_COUNTER_START;

    PuzzleHints(PuzzleScene scene) {
        this.scene = scene;
    }

    /**
     * Build the hint screen for the current hint count and switch to it.
     *
     * From a menu the screen fades in and remembers the menu's phase.
     * After an unlock it appears at once on the newly unlocked hint.
     */
    void open(GameCanvas canvas, boolean fromMenu) {
        if (screen != null) {
            screen.reset();
            screen.hide();
            screen.release();
            screen = null;
        }

        int shown = PuzzleProgress.hintsUsed;
        if (PuzzleProgress.puzzleSolved) {
            shown = 3;
        }

        HintPanels panels = new HintPanels(scene.assets, scene.hintCoins);
        screen = new PuzzleItemGroup();
        if (scene.assets.hintBackground == null) {
            scene.assets.hintBackground = createBackground();
        }

        // PuzzleItemGroup shows this name only in its error dialogs.
        screen.init(canvas.sceneGraph, "SCRIPT_CMD_AddTracePoint", 3, scene.assets.hintBackground);
        panels.addButtons(screen, shown, scene.hintCoins);
        screen.setCursorImage(scene.cursorImage);
        screen.attach(canvas.sceneGraph, PuzzleScene.puzzleLeft, PuzzleScene.puzzleTop);
        screen.hide();
        if (fromMenu) {
            canvas.sceneGraph.startFade(TO_BLACK);
            scene.waitingForBlack = true;
            screen.reset();

            // Buttons are added newest first. Index 2 is the first hint.
            // The seen flag is always set here.
            if (shown == 3 && PuzzleProgress.puzzleSeen) {
                screen.currentIndex = 2;
            }

            returnPhase = scene.phase;
        } else {
            // Buttons are added newest first. Select the unlocked hint.
            if (shown == 3) {
                screen.currentIndex = 0;
            } else {
                screen.currentIndex = 1;
            }

            screen.show();
        }

        scene.setPhase(PHASE_HINTS);
        screen.bringCurrentToFront();
    }

    private static Image createBackground() {
        Image background = Image.createImage(PuzzleScene.puzzleWidth, PuzzleScene.puzzleHeight);
        Graphics graphics = background.getGraphics();
        graphics.setColor(Graphics.getColorOfRGB(249, 249, 223));
        graphics.fillRect(0, 0, PuzzleScene.puzzleWidth, PuzzleScene.puzzleHeight);
        return background;
    }

    /** Handle tab movement, unlock requests and the back button. */
    void updateScreen(GameCanvas canvas) {
        SceneGraph graph = canvas.sceneGraph;
        if (graph.fadeState == FADE_BLACK) {
            if (screen.chooseHighlighted().equals("ret")) {
                close(canvas, graph);
            } else {
                // The screen opened behind the fade. Reveal it.
                screen.show();
                scene.puzzleMenu.hide();
                graph.startFade(FROM_BLACK);
            }

            return;
        }

        if (graph.fadeState == FADE_DARKENING) {
            return;
        }

        String choice = selectFromWrappingMenu(canvas, screen);
        if (choice.equals("")) {
            return;
        }

        if (choice.equals("lock")) {
            AudioPlayer.play(1, scene.sounds[SOUND_CURSOR], 100);
            PuzzleItemGroup confirmation = scene.hintUnlockConfirmation;
            confirmation.currentIndex = 0;
            confirmation.bringCurrentToFront();
            confirmation.show();
            confirmation.update();
            screen.setCursorImage(null);
            scene.setPhase(PHASE_HINT_UNLOCK);
        } else if (choice.equals("ret")) {
            // The original tests the previous phase here but fades either way.
            AudioPlayer.play(1, scene.sounds[SOUND_CANCEL], 100);
            graph.startFade(TO_BLACK);
        } else {
            // Release the pressed "medal" or "hint" button.
            screen.resetButtons(choice);
        }
    }

    /** Return to the menu that opened the screen, then release the screen. */
    private void close(GameCanvas canvas, SceneGraph graph) {
        if (1 != returnPhase) {
            // The retry menu opened the hints. Start the puzzle again.
            scene.restartPuzzle(canvas);
        } else {
            scene.setPhase(PHASE_MENU);
            scene.answerStartDelay = -1;
            scene.giveUpConfirmation.reset();
            scene.puzzleMenu.reset();
            scene.giveUpConfirmation.hide();
            scene.hidePuzzle();
            scene.showPuzzle();
            scene.objects.resetAndShow();
            showMarkers(PuzzleProgress.hintsUsed);
            scene.puzzleMenu.show();
            graph.startFade(FROM_BLACK);
        }

        screen.reset();
        screen.hide();
        screen.release();
        screen = null;
    }

    /** Ask whether to spend a hint coin. "yes" unlocks the next hint. */
    void updateUnlock(GameCanvas canvas) {
        PuzzleItemGroup confirmation = scene.hintUnlockConfirmation;
        String choice = scene.selectFromMenu(canvas, confirmation);
        if (choice.equals("")) {
            return;
        }

        if (choice.equals("yes")) {
            AudioPlayer.play(1, scene.sounds[SOUND_HINT_UNLOCK], 100);
            PuzzleProgress.hintsUsed++;
            scene.hintCoins--;
            open(canvas, false);
        } else if (choice.equals("no")) {
            AudioPlayer.play(1, scene.sounds[SOUND_CANCEL], 100);
        }

        // After "yes" these calls affect the rebuilt screen. The phase is
        // set a second time, so the previous phase also becomes PHASE_HINTS.
        screen.setCursorImage(scene.cursorImage);
        screen.resetButtons("lock");
        confirmation.resetButtons(choice);
        confirmation.hide();
        scene.setPhase(PHASE_HINTS);
    }

    /** Like PuzzleScene.selectFromMenu, but the cursor always wraps. */
    private String selectFromWrappingMenu(GameCanvas canvas, PuzzleItemGroup menu) {
        String choice = "";
        if (canvas.wasKeyPressed(SELECT_KEY)) {
            choice = menu.chooseHighlighted();
        } else if (menu.moveSelectionWithWrap(canvas)) {
            AudioPlayer.play(1, scene.sounds[SOUND_CURSOR], 100);
        }

        menu.update();
        return choice;
    }

    /** Rewind the open screen when the puzzle restarts. */
    void resetScreen() {
        if (screen != null) {
            screen.reset();
        }
    }

    void releaseScreen() {
        screen = PuzzleSetup.releaseScreen(screen);
    }

    /**
     * Show {@code count} stars on each of the three hint button images.
     * Create and attach the stars on the first call.
     */
    void showMarkers(int count) {
        PuzzleItem hintButton = scene.puzzleMenu.findItem("hint");
        if (markers == null) {
            markers = createMarkers(hintButton);
        }

        int hint;
        for (hint = 0; hint < count; hint++) {
            setMarkerVisible(hint, true);
        }

        while (hint < 3) {
            setMarkerVisible(hint, false);
            hint++;
        }
    }

    private ImageSprite[][] createMarkers(PuzzleItem hintButton) {
        ImageSprite[][] stars = new ImageSprite[3][];
        for (int hint = 0; hint < 3; hint++) {
            stars[hint] = new ImageSprite[3];
        }

        stars[0][0] = ImageSprite.create(scene.assets.hintMarkerImage);
        for (int hint = 0; hint < 3; hint++) {
            if (hint > 0) {
                stars[hint][0] = ImageSprite.copyImagePlacement(stars[0][0]);
            }

            stars[hint][0].setPosition(33 + 10 * hint, 4);
            stars[hint][1] = ImageSprite.copyImagePlacement(stars[hint][0]);
            stars[hint][2] = ImageSprite.copyImagePlacement(stars[hint][0]);
        }

        // The button's first three drawables are its normal, highlighted and
        // chosen images.
        for (int state = 0; state < 3; state++) {
            for (int hint = 0; hint < 3; hint++) {
                hintButton.parts[state].addChild(stars[hint][state]);
            }
        }

        return stars;
    }

    private void setMarkerVisible(int hint, boolean visible) {
        markers[hint][0].setVisible(visible);
        markers[hint][1].setVisible(visible);
        markers[hint][2].setVisible(visible);
    }

    /**
     * Blink the stars on the puzzle menu. After a wait of 300 menu updates
     * they alternate between three stars and the used count for 60 updates.
     * Each state lasts ten updates. Then the wait starts again. Input does
     * not restart the wait.
     */
    void blinkMarkers() {
        blinkFrames++;
        if (blinkFrames < 50) {
            return;
        }

        if (blinkFrames >= 110) {
            blinkFrames = BLINK_COUNTER_START;
        } else if ((blinkFrames - 50) / 10 % 2 == 0) {
            showMarkers(3);
        } else {
            showMarkers(PuzzleProgress.hintsUsed);
        }
    }

    void releaseMarkers() {
        if (markers == null) {
            return;
        }

        for (int hint = 0; hint < 3; hint++) {
            for (int state = 0; state < markers[hint].length; state++) {
                if (markers[hint][state] != null) {
                    markers[hint][state].release();
                    markers[hint][state] = null;
                }
            }

            markers[hint] = null;
        }

        markers = null;
    }
}
