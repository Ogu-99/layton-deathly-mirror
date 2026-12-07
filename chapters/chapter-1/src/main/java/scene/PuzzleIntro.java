package scene;

import static scene.PuzzleScene.FADE_BLACK;
import static scene.PuzzleScene.FADE_IDLE;
import static scene.PuzzleScene.FADE_LIGHTENING;
import static scene.PuzzleScene.FROM_BLACK;
import static scene.PuzzleScene.PHASE_INTRO;
import static scene.PuzzleScene.PHASE_MENU;
import static scene.PuzzleScene.SELECT_KEY;
import static scene.PuzzleScene.SOUND_CONFIRM;
import static scene.PuzzleScene.SOUND_MUSIC;
import static scene.PuzzleScene.SOUND_PICARAT_COUNT;
import static scene.PuzzleScene.TO_BLACK;

import c.AudioPlayer;
import c.BitmapNumber;
import c.DrawableNode;
import c.GameCanvas;
import c.GameStrings;
import c.ImageSprite;
import c.MarkupText;
import c.SceneGraph;
import c.TextLabel;
import nazo.PuzzleItemGroup;
import nazo.PuzzleItem;

/**
 * The introduction pages: title card, picarat value and question.
 *
 * A solved puzzle skips the picarat page. The picarat page counts the
 * reward down after each mistake. Closing the question page opens the
 * puzzle menu.
 */
final class PuzzleIntro {
    private static final int REWARD_PAGE = 1;

    // Drawable indices on the question page.
    private static final int QUESTION_REWARD = 3;
    private static final int QUESTION_HINT_COINS = 4;

    private final PuzzleScene scene;

    /** Page sequence of the three introduction pages. */
    PuzzleItemGroup pages;
    /** Start the music when a solved puzzle reaches its question page. */
    boolean musicPendingOnQuestion;
    /**
     * Updates before a settled count may stop the countdown sound. Starting
     * the count sets it to two. The sound therefore plays for at least two
     * updates.
     */
    private int countdownSoundFrames;

    PuzzleIntro(PuzzleScene scene) {
        this.scene = scene;
    }

    /** Create the pages and attach them to the graph. */
    void build(SceneGraph graph) {
        String number = PuzzleProgress.formattedPuzzleId();
        pages = new PuzzleItemGroup();

        // "ナゾ起動時アニメ": puzzle startup animation. PuzzleItemGroup shows
        // this name only in its error dialogs.
        pages.init(graph, "ナゾ起動時アニメ", 2, null);
        pages.addParts(createTitlePage(number), 30, 2, 0, 0);
        pages.addParts(createRewardPage(), -1, 2, 0, 0);
        pages.addParts(createQuestionPage(number), -1, 2, 0, 0);
        pages.attach(graph, PuzzleScene.puzzleLeft, PuzzleScene.puzzleTop);
        if (PuzzleProgress.puzzleSolved) {
            pages.setSkippedIndices(new int[]{REWARD_PAGE});
        }
    }

    private DrawableNode[] createTitlePage(String number) {
        PuzzleAssets assets = scene.assets;
        int[][] positions = PuzzleScene.labelPositions;
        DrawableNode[] nodes = new DrawableNode[3];
        nodes[0] = ImageSprite.create(assets.titleCardImage);
        nodes[1] = assets.createSpacedNumber(PuzzleAssets.TITLE_FONT, number);
        nodes[1].setPosition(positions[2][0], positions[2][1]);

        // "ナゾ 001  <title>": "Puzzle 001" followed by the puzzle title.
        TextLabel title = TextLabel.create("ナゾ " + GameStrings.toFullWidthDigits(number) + "  " + assets.title);
        nodes[2] = title;
        title.setPosition(positions[3][0], positions[3][1]);
        title.setAlignment(1);
        return nodes;
    }

    private DrawableNode[] createRewardPage() {
        PuzzleAssets assets = scene.assets;
        int[][] positions = PuzzleScene.labelPositions;
        int shownReward = scene.picaratRewards[PuzzleProgress.shownRewardIndex];
        DrawableNode[] nodes = new DrawableNode[4];
        nodes[0] = ImageSprite.create(assets.rewardPageImage);

        BitmapNumber reward = assets.createSpacedNumber(PuzzleAssets.LARGE_REWARD_FONT, "" + shownReward);
        nodes[1] = reward;
        reward.setAlignment(2);
        reward.setPosition(positions[4][0], positions[4][1]);

        BitmapNumber fullReward = assets.createNumber(PuzzleAssets.REWARD_FONT, scene.picaratRewards[0]);
        nodes[2] = fullReward;
        fullReward.setAlignment(2);
        fullReward.setPosition(positions[5][0], positions[5][1]);

        BitmapNumber total = assets.createNumber(PuzzleAssets.SMALL_FONT, scene.previousPicarats);
        nodes[3] = total;
        total.setAlignment(2);
        total.setPosition(positions[6][0], positions[6][1]);
        return nodes;
    }

    private DrawableNode[] createQuestionPage(String number) {
        PuzzleAssets assets = scene.assets;
        int[][] positions = PuzzleScene.labelPositions;
        DrawableNode[] nodes = new DrawableNode[5];
        nodes[0] = ImageSprite.create(assets.questionPageImage);
        scene.pageTexts[0] = MarkupText.create(assets.questionText);
        nodes[1] = scene.pageTexts[0];
        nodes[1].setPosition(positions[7][0], positions[7][1]);

        BitmapNumber puzzleNumber = assets.createNumber(PuzzleAssets.SMALL_FONT, number);
        nodes[2] = puzzleNumber;
        puzzleNumber.setAlignment(2);
        puzzleNumber.setPosition(positions[8][0], positions[8][1]);

        BitmapNumber reward = assets.createNumber(PuzzleAssets.HEADER_FONT, scene.currentPicaratReward());
        nodes[QUESTION_REWARD] = reward;
        reward.setAlignment(2);
        reward.setPosition(positions[9][0], positions[9][1]);

        BitmapNumber hintCoins = assets.createHintCoinNumber(scene.hintCoins, false);
        nodes[QUESTION_HINT_COINS] = hintCoins;
        hintCoins.setAlignment(2);
        hintCoins.setPosition(positions[10][0], positions[10][1]);
        return nodes;
    }

    /** Advance the introduction. Closing the question opens the menu. */
    void update(GameCanvas canvas) {
        SceneGraph graph = canvas.sceneGraph;
        if (graph.fadeState == FADE_LIGHTENING) {
            refreshQuestionHeader();
            return;
        }

        if (!pages.update()) {
            // A solved puzzle starts its music on the question page.
            if (PuzzleProgress.puzzleSolved && pages.currentIndex == pages.itemCount - 1 && musicPendingOnQuestion) {
                AudioPlayer.playResumable(0, scene.sounds[SOUND_MUSIC], 100);
                musicPendingOnQuestion = false;
            }

            return;
        }

        if (pages.currentIndex == REWARD_PAGE) {
            updateRewardPage(canvas);
        }

        if (graph.fadeState == FADE_IDLE) {
            if (canvas.wasKeyPressed(SELECT_KEY) && !scene.pageTexts[0].advance()) {
                if (scene.confirmSoundPending) {
                    AudioPlayer.play(1, scene.sounds[SOUND_CONFIRM], 100);
                    scene.confirmSoundPending = false;
                }

                graph.startFade(TO_BLACK);
            }
        } else if (graph.fadeState == FADE_BLACK) {
            openPuzzleMenu(graph);
        }
    }

    private void refreshQuestionHeader() {
        scene.puzzleMenu.hide();
        PuzzleItem question = pages.itemAt(pages.itemCount - 1);
        ((BitmapNumber)question.parts[QUESTION_REWARD]).setText(Integer.toString(scene.currentPicaratReward()));
        ((BitmapNumber)question.parts[QUESTION_HINT_COINS]).setNumber(scene.hintCoins);
    }

    /**
     * Count the shown reward down to the current reward, one per update.
     * Without a mistake the page shows the current reward at once. Select
     * continues once the count is complete or has reached zero.
     */
    private void updateRewardPage(GameCanvas canvas) {
        PuzzleItem page = pages.itemAt(REWARD_PAGE);
        int mistakes = PuzzleProgress.mistakeCount;
        int[] rewards = scene.picaratRewards;
        int currentReward = scene.currentPicaratReward();
        if (0 < mistakes && mistakes < rewards.length) {
            if (currentReward < scene.animatedPicarats) {
                if (rewards[mistakes - 1] == scene.animatedPicarats) {
                    AudioPlayer.play(1, scene.sounds[SOUND_PICARAT_COUNT], 100);
                    countdownSoundFrames = 2;
                }

                scene.animatedPicarats--;
                countdownSoundFrames--;
            } else {
                scene.animatedPicarats = currentReward;
                if (countdownSoundFrames <= 0) {
                    AudioPlayer.stop(1);
                }

                countdownSoundFrames--;
            }

            ((BitmapNumber)page.parts[1]).setText(Integer.toString(scene.animatedPicarats));
        } else {
            ((BitmapNumber)page.parts[1]).setText(Integer.toString(currentReward));
        }

        boolean settled = scene.animatedPicarats == currentReward || scene.animatedPicarats == 0;
        if (canvas.wasKeyPressed(SELECT_KEY) && settled) {
            // A state of one ends the held page on the next update.
            page.state = 1;
            PuzzleProgress.shownRewardIndex = mistakes;
            AudioPlayer.stop(1);
            AudioPlayer.playResumable(0, scene.sounds[SOUND_MUSIC], 100);
        }
    }

    private void openPuzzleMenu(SceneGraph graph) {
        pages.hide();
        scene.hidePuzzle();
        scene.showPuzzle();
        graph.startFade(FROM_BLACK);
        scene.objects.resetAndShow();
        scene.puzzleMenu.reset();
        scene.hints.showMarkers(PuzzleProgress.hintsUsed);
        scene.puzzleMenu.show();
        scene.setPhase(PHASE_MENU);
        scene.answerStartDelay = -1;
    }

    /** Show the question page again from the puzzle menu. */
    void reopenQuestion(GameCanvas canvas) {
        scene.setPhase(PHASE_INTRO);
        pages.reset();
        pages.currentIndex = pages.itemCount - 1;
        scene.confirmSoundPending = true;
        PuzzleItem question = pages.itemAt(pages.currentIndex);
        ((BitmapNumber)question.parts[QUESTION_HINT_COINS]).setNumber(scene.hintCoins);
        pages.show();
        canvas.sceneGraph.startFade(TO_BLACK);
        scene.waitingForBlack = true;
    }

    void release() {
        if (pages != null) {
            pages.release();
            pages = null;
        }
    }
}
