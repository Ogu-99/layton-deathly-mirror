package scene;

import static scene.PuzzleScene.FADE_BLACK;
import static scene.PuzzleScene.FADE_DARKENING;
import static scene.PuzzleScene.FADE_IDLE;
import static scene.PuzzleScene.FADE_LIGHTENING;
import static scene.PuzzleScene.FROM_BLACK;
import static scene.PuzzleScene.PHASE_ANSWER;
import static scene.PuzzleScene.PHASE_MENU;
import static scene.PuzzleScene.SELECT_KEY;
import static scene.PuzzleScene.SOUND_CANCEL;
import static scene.PuzzleScene.SOUND_CONFIRM;
import static scene.PuzzleScene.SOUND_CURSOR;
import static scene.PuzzleScene.TO_BLACK;

import c.AudioPlayer;
import c.GameCanvas;
import c.SceneGraph;
import nazo.PuzzleItemGroup;

/**
 * The answering phase, its answer menu and the pre-answer animation.
 *
 * The answer menu responds to shortcut keys only. Its "return" button
 * goes back to the puzzle menu after a short delay. Its "answer" and
 * "reset" buttons are reported to the puzzle subclass.
 */
final class PuzzleAnswering {
    /** Updates that a pressed answer menu button stays pressed. */
    private static final int PRESS_UPDATES = 5;

    private final PuzzleScene scene;

    /** Updates until a pressed return button completes. Minus one is idle. */
    private int returnDelay;
    /** Updates until a pressed reset button is released. Minus one is idle. */
    private int resetReleaseDelay;

    PuzzleAnswering(PuzzleScene scene) {
        this.scene = scene;
    }

    /** Show the answer controls and the answer menu. */
    void start() {
        scene.setPhase(PHASE_ANSWER);
        scene.beginAnswer();
        scene.puzzleMenu.hide();
        scene.answerMenu.show();
        resetReleaseDelay = -1;
        returnDelay = -1;
    }

    /** See {@link PuzzleScene#pollAnswerMenu}. */
    String pollAnswerMenu(GameCanvas canvas) {
        PuzzleItemGroup answerMenu = scene.answerMenu;
        if (returnDelay == 0) {
            completeReturn();
            return "return";
        }

        if (returnDelay > 0) {
            returnDelay--;
            PuzzleScene.pollShortcutKey(canvas, answerMenu);
            return "pre_return";
        }

        if (resetReleaseDelay > 0) {
            resetReleaseDelay--;
        } else if (resetReleaseDelay == 0) {
            answerMenu.currentIndex = -1;
            answerMenu.resetButtons("reset");
            answerMenu.update();
        }

        String choice = PuzzleScene.pollShortcutKey(canvas, answerMenu);
        if (choice.equals("return")) {
            AudioPlayer.play(1, scene.sounds[SOUND_CANCEL], 100);
            returnDelay = PRESS_UPDATES;
            choice = "pre_return";
            scene.hidePuzzle();
            scene.showPuzzle();
            scene.objects.show();
            answerMenu.show();
        } else if (choice.equals("reset")) {
            AudioPlayer.play(1, scene.sounds[SOUND_CANCEL], 100);
            resetReleaseDelay = PRESS_UPDATES;
        } else if (choice.equals("answer")) {
            // The "answer" button is released when judgment starts. The
            // original also starts the reset button's release delay here.
            AudioPlayer.play(1, scene.sounds[SOUND_CONFIRM], 100);
            resetReleaseDelay = PRESS_UPDATES;
        }

        return choice;
    }

    /** Leave the answer controls and show the puzzle menu again. */
    private void completeReturn() {
        PuzzleItemGroup answerMenu = scene.answerMenu;
        scene.setPhase(PHASE_MENU);
        scene.answerStartDelay = -1;
        scene.hidePuzzle();
        scene.showPuzzle();
        answerMenu.hide();
        scene.objects.show();
        scene.puzzleMenu.reset();
        scene.puzzleMenu.show();
        answerMenu.currentIndex = -1;
        answerMenu.resetButtons("return");
        answerMenu.update();
    }

    /**
     * Forward input to the puzzle and to its objects while answering.
     * After the pre-answer animation this first fades in the controls.
     */
    void update(GameCanvas canvas) {
        SceneGraph graph = canvas.sceneGraph;
        if (graph.fadeState == FADE_DARKENING) {
            return;
        }

        if (graph.fadeState == FADE_BLACK) {
            // The pre-answer animation has finished behind the fade.
            PuzzleItemGroup animation = scene.objects.preAnswerAnimation;
            graph.startFade(FROM_BLACK);
            animation.hide();
            animation.reset();
            scene.showPuzzle();
            scene.beginAnswer();
            scene.answerMenu.show();
        } else if (graph.fadeState != FADE_LIGHTENING) {
            scene.updateAnswer(canvas);
            PuzzleObjects objects = scene.objects;
            for (int index = objects.firstNonAnimationIndex; index < objects.objects.length; index++) {
                if (objects.objects[index].moveSelection(canvas)) {
                    AudioPlayer.play(1, scene.sounds[SOUND_CURSOR], 100);
                }

                objects.objects[index].update();
            }
        }
    }

    /**
     * Advance the animation. Select on a held page moves to the next page.
     * Select on the last page fades out and starts answering.
     */
    void updatePreAnswerAnimation(GameCanvas canvas) {
        PuzzleItemGroup animation = scene.objects.preAnswerAnimation;
        if (!animation.update()) {
            return;
        }

        if (canvas.sceneGraph.fadeState != FADE_IDLE || !canvas.wasKeyPressed(SELECT_KEY)) {
            return;
        }

        if (animation.currentIndex + 1 >= animation.itemCount) {
            canvas.sceneGraph.startFade(TO_BLACK);
            scene.setPhase(PHASE_ANSWER);
            resetReleaseDelay = -1;
            returnDelay = -1;
        } else {
            // A state of one ends the held page on the next update.
            animation.itemAt(animation.currentIndex).state = 1;
        }
    }
}
