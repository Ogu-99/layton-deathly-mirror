package scene;

import static scene.PuzzleScene.FADE_BLACK;
import static scene.PuzzleScene.FADE_DARKENING;
import static scene.PuzzleScene.FADE_LIGHTENING;
import static scene.PuzzleScene.FROM_BLACK;
import static scene.PuzzleScene.PHASE_JUDGMENT;
import static scene.PuzzleScene.PHASE_JUDGMENT_START;
import static scene.PuzzleScene.PHASE_RETRY_MENU;
import static scene.PuzzleScene.PHASE_SOLVED_MENU;
import static scene.PuzzleScene.SELECT_KEY;
import static scene.PuzzleScene.SOUND_CONFIRM;
import static scene.PuzzleScene.SOUND_MUSIC;
import static scene.PuzzleScene.SOUND_PICARAT_COUNT;
import static scene.PuzzleScene.TO_BLACK;

import c.AudioPlayer;
import c.BitmapNumber;
import c.DrawableNode;
import c.GameCanvas;
import c.ImageSprite;
import c.MarkupText;
import c.SceneGraph;
import com.nttdocomo.ui.Graphics;
import nazo.PuzzleItemGroup;
import nazo.PuzzleItem;
import nazo.PuzzleArchive;

/**
 * The judgment animation, the picarat reward and the result texts.
 *
 * Each result has a page sequence from the common archive. Its animation
 * pages come first. A correct sequence then has the earned-picarat page,
 * the answer image, the explanation and the answer image again. That last
 * page shows the image when the player asks for it from the solved menu.
 * An incorrect sequence ends with its text page.
 */
final class PuzzleJudgment {
    static final int CORRECT = 0;
    static final int INCORRECT = 1;

    // Pages counted back from the end of the correct sequence.
    private static final int EARNED_PAGE_FROM_END = 4;
    private static final int ANSWER_IMAGE_FROM_END = 3;
    private static final int EXPLANATION_FROM_END = 2;
    static final int HELD_IMAGE_FROM_END = 1;

    private final PuzzleScene scene;
    private final JudgmentCues cues;

    /** Page sequences indexed by result. */
    PuzzleItemGroup[] sequences;
    /** CORRECT or INCORRECT for the latest judged answer. */
    int result;
    /**
     * Selects the judgment pages and voices. Variant 0 uses common objects
     * 4 and 5 with the voice sounds 11 to 19. Variant 1 uses objects 6 and
     * 7 with the voice sounds 20 to 28.
     */
    int judgeVariant;

    PuzzleJudgment(PuzzleScene scene) {
        this.scene = scene;
        this.cues = new JudgmentCues(scene, this);
    }

    /** Read the judge variant and the cue delays from the archives. */
    void readSettings(PuzzleArchive puzzleArchive, PuzzleArchive commonArchive) {
        judgeVariant = puzzleArchive.intValues[1];
        cues.readDelays(commonArchive);
    }

    void advanceClock() {
        cues.advanceClock();
    }

    /** Create the result pages for the judge variant and attach them. */
    void build(SceneGraph graph) {
        PuzzleArchive common = scene.commonArchive;
        sequences = new PuzzleItemGroup[2];
        sequences[CORRECT] = (PuzzleItemGroup)common.objects[4 + 2 * judgeVariant];
        sequences[INCORRECT] = (PuzzleItemGroup)common.objects[5 + 2 * judgeVariant];

        PuzzleItemGroup correct = sequences[CORRECT];
        centerPages(correct);
        int animationPages = correct.itemCount;
        correct.addParts(createEarnedPage(), -1, 2, 0, 0);
        correct.addAnimationFrame(scene.assets.answerImage, 30, 2, 0, 0);
        correct.addParts(createExplanationPage(), -1, 1, 0, 0);
        correct.addAnimationFrame(scene.assets.answerImage, -1, 1, 0, 0);
        if (PuzzleProgress.puzzleSolved) {
            // A solved puzzle earns nothing again. Skip the earned page.
            correct.setSkippedIndices(new int[]{animationPages});
        }

        correct.attach(graph, PuzzleScene.puzzleLeft, PuzzleScene.puzzleTop);

        PuzzleItemGroup incorrect = sequences[INCORRECT];
        centerPages(incorrect);
        incorrect.addParts(createIncorrectPage(), -1, 1, 0, 0);
        incorrect.attach(graph, PuzzleScene.puzzleLeft, PuzzleScene.puzzleTop);
    }

    /** Center the first drawable of each animation page horizontally. */
    private static void centerPages(PuzzleItemGroup sequence) {
        for (int index = 0; index < sequence.itemCount; index++) {
            PuzzleItem page = sequence.itemAt(index);
            int x = (PuzzleScene.puzzleWidth - page.parts[0].getWidth()) / 2;
            page.parts[0].setPosition(x, 0);
        }
    }

    private DrawableNode[] createEarnedPage() {
        PuzzleAssets assets = scene.assets;
        int[][] positions = PuzzleScene.labelPositions;
        DrawableNode[] nodes = new DrawableNode[3];
        nodes[0] = ImageSprite.create(assets.resultPageImages[2]);

        BitmapNumber earned = assets.createNumber(PuzzleAssets.REWARD_FONT, scene.currentPicaratReward());
        nodes[1] = earned;
        earned.setAlignment(2);
        earned.setPosition(positions[11][0], positions[11][1]);

        BitmapNumber total = assets.createNumber(PuzzleAssets.TOTAL_FONT, scene.previousPicarats);
        nodes[2] = total;
        total.setAlignment(2);
        total.setPosition(positions[12][0], positions[12][1]);
        return nodes;
    }

    private DrawableNode[] createExplanationPage() {
        PuzzleAssets assets = scene.assets;
        int[][] positions = PuzzleScene.labelPositions;
        DrawableNode[] nodes = new DrawableNode[4];
        scene.pageTexts[1] = MarkupText.create(assets.resultTexts[0]);
        nodes[1] = scene.pageTexts[1];
        nodes[1].setPosition(positions[13][0], positions[13][1]);
        nodes[0] = ImageSprite.create(assets.resultPageImages[0]);

        String number = PuzzleProgress.formattedPuzzleId();
        BitmapNumber puzzleNumber = assets.createNumber(PuzzleAssets.SMALL_FONT, number);
        nodes[2] = puzzleNumber;
        puzzleNumber.setAlignment(2);
        puzzleNumber.setPosition(positions[14][0], positions[14][1]);

        BitmapNumber hintCoins = assets.createHintCoinNumber(scene.hintCoins, false);
        nodes[3] = hintCoins;
        hintCoins.setAlignment(2);
        hintCoins.setPosition(positions[15][0], positions[15][1]);
        return nodes;
    }

    private DrawableNode[] createIncorrectPage() {
        DrawableNode[] nodes = new DrawableNode[2];
        scene.pageTexts[2] = MarkupText.create(scene.assets.resultTexts[1]);
        nodes[1] = scene.pageTexts[2];
        nodes[1].setPosition(PuzzleScene.labelPositions[16][0], PuzzleScene.labelPositions[16][1]);
        nodes[0] = ImageSprite.create(scene.assets.resultPageImages[1]);
        return nodes;
    }

    /** Record the result, schedule the cues and fade to black. */
    void start(GameCanvas canvas, boolean correct) {
        result = correct ? CORRECT : INCORRECT;
        scene.setPhase(PHASE_JUDGMENT_START);
        cues.schedule();
        canvas.sceneGraph.startFade(TO_BLACK);
    }

    /**
     * Wait in black until the result cue, then show the result pages.
     * Switch to the judgment phase when the screen has faded in.
     */
    void updateStart(GameCanvas canvas) {
        SceneGraph graph = canvas.sceneGraph;
        if (graph.fadeState == FADE_DARKENING) {
            return;
        }

        if (graph.fadeState == FADE_BLACK) {
            scene.answerMenu.currentIndex = -1;
            scene.answerMenu.resetButtons("answer");
            scene.answerMenu.update();
            canvas.method_350(3);
            cues.play();
            if (cues.resultDue()) {
                showResultPages(canvas);
            }
        } else if (graph.fadeState != FADE_LIGHTENING) {
            scene.setPhase(PHASE_JUDGMENT);
            if (result == CORRECT) {
                PuzzleItem earned = pageFromEnd(sequences[result], EARNED_PAGE_FROM_END);
                ((BitmapNumber)earned.parts[1]).setText(Integer.toString(scene.currentPicaratReward()));
                ((BitmapNumber)earned.parts[2]).setText(Integer.toString(scene.previousPicarats));
                scene.animatedPicarats = 0;
            }
        }
    }

    private void showResultPages(GameCanvas canvas) {
        canvas.sceneGraph.startFade(FROM_BLACK);
        canvas.setBackground(Graphics.getColorOfRGB(0, 0, 0));
        scene.answerMenu.reset();
        scene.resetAnswer();
        scene.hidePuzzle();
        scene.puzzleMenu.reset();
        scene.objects.reset();
        PuzzleItemGroup sequence = sequences[result];
        if (result == CORRECT) {
            PuzzleItem explanation = pageFromEnd(sequence, EXPLANATION_FROM_END);
            ((BitmapNumber)explanation.parts[3]).setText(Integer.toString(scene.hintCoins));
        }

        sequence.show();
    }

    /** Play the result pages and count the earned picarats. */
    void update(GameCanvas canvas) {
        cues.play();
        PuzzleItemGroup sequence = sequences[result];
        if (sequence.update()) {
            if (result == CORRECT) {
                updateCorrectPages(canvas, sequence);
            } else if (canvas.wasKeyPressed(SELECT_KEY) && !scene.pageTexts[1 + result].advance()) {
                showRetryMenu(canvas);
            }

            return;
        }

        // The last animation page shows the verdict. The original calls
        // GameCanvas.method_350 there. Its body is empty in every chapter.
        int lastAnimationFromEnd = result == CORRECT ? 5 : 2;
        if (sequence.currentIndex == sequence.itemCount - lastAnimationFromEnd) {
            canvas.method_350(3);
        }
    }

    /**
     * Handle a held page of the correct sequence. Select on the image that
     * the solved menu requested goes back to the explanation. The solved
     * menu opens once the explanation has been read.
     */
    private void updateCorrectPages(GameCanvas canvas, PuzzleItemGroup sequence) {
        MarkupText explanation = scene.pageTexts[1 + result];
        int fromEnd = sequence.itemCount - sequence.currentIndex;
        if (fromEnd == EARNED_PAGE_FROM_END) {
            updateEarnedPage(canvas, sequence);
        } else if (fromEnd == HELD_IMAGE_FROM_END) {
            if (canvas.wasKeyPressed(SELECT_KEY)) {
                if (!explanation.advance()) {
                    sequence.currentIndex = sequence.itemCount - EXPLANATION_FROM_END;
                    canvas.sceneGraph.startFade(TO_BLACK);
                }

                if (scene.confirmSoundPending) {
                    AudioPlayer.play(1, scene.sounds[SOUND_CONFIRM], 100);
                    scene.confirmSoundPending = false;
                }
            }
        } else if (explanation.isRevealComplete()) {
            showSolvedMenu();
        } else if (canvas.wasKeyPressed(SELECT_KEY) && !explanation.advance()) {
            showSolvedMenu();
        }
    }

    private void showSolvedMenu() {
        scene.solvedMenu.reset();
        scene.solvedMenu.show();
        scene.setPhase(PHASE_SOLVED_MENU);
    }

    /**
     * Move the reward into the total. Larger rewards move faster. Select
     * continues once the whole reward has moved.
     */
    private void updateEarnedPage(GameCanvas canvas, PuzzleItemGroup sequence) {
        int reward = scene.currentPicaratReward();
        if (scene.animatedPicarats <= reward) {
            PuzzleItem earned = pageFromEnd(sequence, EARNED_PAGE_FROM_END);
            ((BitmapNumber)earned.parts[1]).setText(Integer.toString(reward - scene.animatedPicarats));
            int total = scene.previousPicarats + scene.animatedPicarats;
            ((BitmapNumber)earned.parts[2]).setText(Integer.toString(total));
            if (scene.animatedPicarats == 0) {
                AudioPlayer.play(2, scene.sounds[SOUND_PICARAT_COUNT], 100);
            }

            scene.animatedPicarats += countStep(reward);
            if (reward - scene.animatedPicarats <= 0) {
                scene.animatedPicarats = reward;
                AudioPlayer.stop(2);
            }
        } else {
            AudioPlayer.stop(2);
        }

        if (canvas.wasKeyPressed(SELECT_KEY) && reward - scene.animatedPicarats == 0) {
            AudioPlayer.stop(2);
            if (!PuzzleProgress.puzzleSolved && result == CORRECT) {
                AudioPlayer.playResumable(0, scene.sounds[SOUND_MUSIC], 100);
            }

            sequence.currentIndex = sequence.itemCount - ANSWER_IMAGE_FROM_END;
            canvas.sceneGraph.startFade(TO_BLACK);
        }
    }

    private static int countStep(int reward) {
        if (15 > reward) {
            return 1;
        } else if (30 > reward) {
            return 2;
        } else if (45 > reward) {
            return 3;
        } else if (60 > reward) {
            return 4;
        } else if (75 > reward) {
            return 5;
        }

        return 6;
    }

    /** Count the mistake for an unsolved puzzle and fade to the retry menu. */
    private void showRetryMenu(GameCanvas canvas) {
        int reward = scene.currentPicaratReward();
        scene.setPhase(PHASE_RETRY_MENU);
        canvas.sceneGraph.startFade(TO_BLACK);
        scene.animatedPicarats = reward;
        if (PuzzleProgress.puzzleSolved) {
            return;
        }

        // The picarat page later counts down from this reward.
        PuzzleItem rewardPage = scene.intro.pages.itemAt(1);
        ((BitmapNumber)rewardPage.parts[1]).setText(Integer.toString(reward));
        PuzzleProgress.mistakeCount++;
        if (PuzzleProgress.mistakeCount >= scene.picaratRewards.length) {
            PuzzleProgress.mistakeCount = scene.picaratRewards.length - 1;
        }
    }

    private static PuzzleItem pageFromEnd(PuzzleItemGroup sequence, int pagesFromEnd) {
        return sequence.itemAt(sequence.itemCount - pagesFromEnd);
    }

    void releaseSequences() {
        if (sequences == null) {
            return;
        }

        sequences[0].release();
        sequences[1].release();
        sequences[0] = null;
        sequences[1] = null;
        sequences = null;
    }

    void releaseTimers() {
        cues.releaseTimers();
    }
}
