package scene;

import static scene.PuzzleScene.FADE_BLACK;
import static scene.PuzzleScene.FADE_DARKENING;
import static scene.PuzzleScene.FADE_IDLE;
import static scene.PuzzleScene.FADE_LIGHTENING;
import static scene.PuzzleScene.FROM_BLACK;
import static scene.PuzzleScene.PHASE_EXIT;
import static scene.PuzzleScene.PHASE_GIVE_UP;
import static scene.PuzzleScene.PHASE_JUDGMENT;
import static scene.PuzzleScene.PHASE_MENU;
import static scene.PuzzleScene.PHASE_PRE_ANSWER_ANIMATION;
import static scene.PuzzleScene.PHASE_RETRY;
import static scene.PuzzleScene.SOUND_CANCEL;
import static scene.PuzzleScene.SOUND_CONFIRM;
import static scene.PuzzleScene.TO_BLACK;

import c.AudioPlayer;
import c.GameCanvas;
import c.GameStrings;
import c.ImageSprite;
import c.SceneGraph;
import c.TextLabel;
import nazo.PuzzleItemGroup;

/**
 * The puzzle menu, the give-up confirmation and the result menus.
 *
 * The puzzle menu offers "answer", "hint", "giveup" and "question". The
 * retry menu follows a wrong answer and offers "retry", "hint" and
 * "giveup". Giving up leaves the puzzle without solving it. The puzzle
 * menu asks first with "yes" and "no". The solved menu follows the answer
 * explanation and offers "image" and "exit".
 */
final class PuzzleMenus {
    /** Updates between choosing "answer" and showing the answer controls. */
    private static final int ANSWER_DELAY = 5;

    private final PuzzleScene scene;

    PuzzleMenus(PuzzleScene scene) {
        this.scene = scene;
    }

    /** Add the puzzle title and number to the give-up confirmation. */
    void addGiveUpTitle(ImageSprite root) {
        int[][] positions = PuzzleScene.labelPositions;
        String number = PuzzleProgress.formattedPuzzleId();
        TextLabel title = TextLabel.create(scene.assets.title);
        title.setPosition(positions[0][0], positions[0][1]);
        title.setAlignment(1);
        title.setVisible(true);

        // "ナゾ 001": "Puzzle 001".
        TextLabel puzzleNumber = TextLabel.create("ナゾ " + GameStrings.toFullWidthDigits(number));
        puzzleNumber.setPosition(positions[1][0], positions[1][1]);
        puzzleNumber.setVisible(true);
        root.addChild(title);
        root.addChild(puzzleNumber);
    }

    /** Handle the puzzle menu. "answer" starts answering after a delay. */
    void updatePuzzleMenu(GameCanvas canvas) {
        if (scene.answerStartDelay > 0) {
            scene.answerStartDelay--;
            return;
        }

        if (scene.answerStartDelay == 0) {
            startAnswerOrAnimation();
            return;
        }

        String choice = scene.selectFromMenu(canvas, scene.puzzleMenu);
        if (choice.equals("")) {
            choice = PuzzleScene.pollShortcutKey(canvas, scene.puzzleMenu);
        }

        if (!choice.equals("")) {
            handlePuzzleMenuChoice(canvas, choice);
        }

        scene.objects.update();
        scene.hints.blinkMarkers();
    }

    /** Play the pre-answer animation once. Otherwise start answering. */
    private void startAnswerOrAnimation() {
        boolean firstAttempt = PuzzleProgress.mistakeCount == 0;
        boolean animationPending = PuzzleProgress.preAnswerAnimationShown == 0;
        PuzzleItemGroup animation = scene.objects.preAnswerAnimation;
        if (animation != null && firstAttempt && animationPending) {
            scene.setPhase(PHASE_PRE_ANSWER_ANIMATION);
            scene.puzzleMenu.hide();
            animation.show();
            animation.update();
            PuzzleProgress.preAnswerAnimationShown = 1;
        } else {
            scene.answering.start();
        }
    }

    private void handlePuzzleMenuChoice(GameCanvas canvas, String choice) {
        if (choice.equals("hint")) {
            AudioPlayer.play(1, scene.sounds[SOUND_CONFIRM], 100);
            scene.hints.open(canvas, true);
        } else if (choice.equals("answer")) {
            scene.answerStartDelay = ANSWER_DELAY;
            AudioPlayer.play(1, scene.sounds[SOUND_CONFIRM], 100);
        } else if (choice.equals("giveup")) {
            AudioPlayer.play(1, scene.sounds[SOUND_CONFIRM], 100);
            canvas.sceneGraph.startFade(TO_BLACK);
            scene.setPhase(PHASE_GIVE_UP);
        } else if (choice.equals("question")) {
            AudioPlayer.play(1, scene.sounds[SOUND_CONFIRM], 100);
            scene.intro.reopenQuestion(canvas);
        }
    }

    /** Ask whether to leave the puzzle unsolved. "yes" leaves it. */
    void updateGiveUp(GameCanvas canvas) {
        SceneGraph graph = canvas.sceneGraph;
        if (graph.fadeState == FADE_DARKENING) {
            return;
        }

        if (graph.fadeState == FADE_BLACK) {
            graph.startFade(FROM_BLACK);
            scene.giveUpConfirmation.reset();
            scene.puzzleMenu.reset();
            scene.objects.resetAndHide();

            scene.giveUpConfirmation.show();
            return;
        }

        if (graph.fadeState == FADE_LIGHTENING) {
            return;
        }

        String choice = scene.selectFromMenu(canvas, scene.giveUpConfirmation);
        if (choice.equals("yes")) {
            AudioPlayer.play(1, scene.sounds[SOUND_CONFIRM], 100);
            finishPuzzle(canvas, false);
            scene.resetAnswer();
        } else if (choice.equals("no")) {
            AudioPlayer.play(1, scene.sounds[SOUND_CANCEL], 100);
            scene.setPhase(PHASE_MENU);
            scene.answerStartDelay = -1;
            scene.giveUpConfirmation.reset();
            scene.showPuzzle();
            scene.objects.show();
            scene.puzzleMenu.show();
            graph.startFade(FROM_BLACK);
        }
    }

    /** Offer another attempt, a hint or giving up after a wrong answer. */
    void updateRetryMenu(GameCanvas canvas) {
        SceneGraph graph = canvas.sceneGraph;
        if (graph.fadeState == FADE_DARKENING) {
            return;
        }

        if (graph.fadeState == FADE_BLACK) {
            graph.startFade(FROM_BLACK);
            scene.judgment.sequences[scene.judgment.result].hide();
            scene.retryMenu.reset();
            scene.retryMenu.show();
            return;
        }

        if (graph.fadeState == FADE_LIGHTENING) {
            return;
        }

        String choice = scene.selectFromMenu(canvas, scene.retryMenu);
        if (choice.equals("retry")) {
            AudioPlayer.play(1, scene.sounds[SOUND_CONFIRM], 100);
            retryPuzzle(canvas);
        } else if (choice.equals("hint")) {
            AudioPlayer.play(1, scene.sounds[SOUND_CONFIRM], 100);
            scene.hints.open(canvas, true);
        } else if (choice.equals("giveup")) {
            AudioPlayer.play(1, scene.sounds[SOUND_CONFIRM], 100);
            finishPuzzle(canvas, false);
        }
    }

    /** Show the answer image again or leave the solved puzzle. */
    void updateSolvedMenu(GameCanvas canvas) {
        SceneGraph graph = canvas.sceneGraph;
        if (graph.fadeState == FADE_BLACK) {
            scene.solvedMenu.reset();
            scene.setPhase(PHASE_JUDGMENT);
            return;
        }

        if (graph.fadeState != FADE_IDLE) {
            return;
        }

        String choice = scene.selectFromMenu(canvas, scene.solvedMenu);
        if (choice.equals("")) {
            choice = PuzzleScene.pollShortcutKey(canvas, scene.solvedMenu);
        }

        if (choice.equals("")) {
            return;
        }

        if (choice.equals("image")) {
            AudioPlayer.play(1, scene.sounds[SOUND_CONFIRM], 100);
            graph.startFade(TO_BLACK);
            scene.confirmSoundPending = true;
            PuzzleItemGroup sequence = scene.judgment.sequences[scene.judgment.result];
            sequence.currentIndex = sequence.itemCount - PuzzleJudgment.HELD_IMAGE_FROM_END;
        } else if (choice.equals("exit")) {
            AudioPlayer.play(1, scene.sounds[SOUND_CONFIRM], 100);
            finishPuzzle(canvas, true);
        }

        scene.animatedPicarats = scene.currentPicaratReward();
    }

    /** Fade out before restarting the puzzle from its introduction. */
    private void retryPuzzle(GameCanvas canvas) {
        scene.setPhase(PHASE_RETRY);
        canvas.sceneGraph.startFade(TO_BLACK);
        scene.waitingForBlack = true;
    }

    /**
     * Save progress and the reward, then fade out the music and the screen.
     *
     * A puzzle that the save data records as solved counts as solved.
     * Picarats are added only when the game state had no solved flag for
     * the puzzle.
     */
    private void finishPuzzle(GameCanvas canvas, boolean solved) {
        int puzzleId = PuzzleProgress.puzzleId;
        PuzzleProgress.puzzleSolved = solved;
        if (canvas.saveData.getPuzzleStatus(puzzleId) == 2) {
            PuzzleProgress.puzzleSolved = true;
            canvas.gameState.addPuzzleFlags(puzzleId, 2);
        }

        AudioPlayer.startVolumeFade(0, 30, 2);
        if (PuzzleProgress.puzzleSolved && !canvas.gameState.hasPuzzleFlags(puzzleId, 2)) {
            canvas.saveData.setPicarats(scene.previousPicarats + scene.currentPicaratReward());
        }

        PuzzleProgress.save(canvas, scene);
        canvas.saveData.setHintCoins(scene.hintCoins);
        canvas.sceneGraph.startFade(TO_BLACK);
        canvas.sceneGraph.requestOverlayAfterFade();
        scene.waitingForBlack = true;
        scene.setPhase(PHASE_EXIT);
    }
}
