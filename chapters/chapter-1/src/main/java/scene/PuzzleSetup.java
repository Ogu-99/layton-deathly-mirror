package scene;

import static scene.PuzzleScene.SOUND_CANCEL;
import static scene.PuzzleScene.SOUND_CONFIRM;
import static scene.PuzzleScene.SOUND_COUNT;
import static scene.PuzzleScene.SOUND_CURSOR;

import c.GameCanvas;
import c.SceneGraph;
import com.nttdocomo.ui.MediaSound;
import nazo.PuzzleItemGroup;
import nazo.PuzzleArchive;

/**
 * Loads the archive data of a puzzle scene and releases it again.
 *
 * The common archive's objects 0 to 3 are the retry menu, the puzzle menu,
 * the give-up confirmation and the solved menu. Objects 4 to 7 are the
 * judgment sequences and object 8 is the hint unlock confirmation. The
 * puzzle archive names the answer menu, object 9 or 10.
 */
final class PuzzleSetup {
    private final PuzzleScene scene;

    PuzzleSetup(PuzzleScene scene) {
        this.scene = scene;
    }

    /** Read texts, rewards, sounds, images and the common screens. */
    void load() {
        scene.assets.readTexts(scene.puzzleArchive);
        readParameters();
        scene.assets.loadImages(scene.commonArchive);
        loadCommonScreens();
    }

    /**
     * Read the puzzle's int table and the common sound table.
     *
     * The puzzle table holds the puzzle ID, the judge variant and the
     * reward count. The rewards follow, then the answer image index and
     * the answer menu's object index.
     */
    private void readParameters() {
        PuzzleArchive puzzleArchive = scene.puzzleArchive;
        PuzzleArchive commonArchive = scene.commonArchive;
        int rewardCount = puzzleArchive.intValues[2];
        scene.picaratRewards = new int[rewardCount];
        int index;
        for (index = 0; index < puzzleArchive.intValues[2]; index++) {
            scene.picaratRewards[index] = puzzleArchive.intValues[3 + index];
        }

        scene.assets.answerImage = puzzleArchive.imageAt(puzzleArchive.intValues[3 + index]);
        scene.assets.answerMenuIndex = puzzleArchive.intValues[3 + index + 1];

        // The common int table stores its sound list offset in entry zero.
        int soundTable = commonArchive.intValues[0];
        scene.sounds = new MediaSound[SOUND_COUNT];
        MediaSound[] sounds = scene.sounds;
        for (int sound = 0; sound < SOUND_COUNT; sound++) {
            sounds[sound] = commonArchive.soundAt(commonArchive.intValues[sound + soundTable]);
        }

        sounds[SOUND_CONFIRM] = GameCanvas.commonResources.sound("se_011.mld");
        sounds[SOUND_CANCEL] = GameCanvas.commonResources.sound("se_004.mld");
        sounds[SOUND_CURSOR] = GameCanvas.commonResources.sound("se_018.mld");
        scene.judgment.readSettings(puzzleArchive, commonArchive);
    }

    private void loadCommonScreens() {
        Object[] objects = scene.commonArchive.objects;
        scene.cursorImage = GameCanvas.commonResources.image("i_cur.gif");
        scene.retryMenu = (PuzzleItemGroup)objects[0];
        scene.retryMenu.setCursorImage(scene.cursorImage);
        scene.puzzleMenu = (PuzzleItemGroup)objects[1];
        scene.puzzleMenu.setCursorImage(scene.cursorImage);
        scene.giveUpConfirmation = (PuzzleItemGroup)objects[2];
        scene.giveUpConfirmation.setCursorImage(scene.cursorImage);
        scene.menus.addGiveUpTitle(scene.giveUpConfirmation.container);
        scene.solvedMenu = (PuzzleItemGroup)objects[3];
        scene.solvedMenu.setCursorImage(scene.cursorImage);

        // The answer menu uses shortcut keys and has no cursor.
        scene.answerMenu = (PuzzleItemGroup)objects[scene.assets.answerMenuIndex];
        scene.hintUnlockConfirmation = (PuzzleItemGroup)objects[8];
        scene.hintUnlockConfirmation.setCursorImage(scene.cursorImage);
    }

    /** Attach the controls and screens. Later screens draw on top. */
    void attachScreens(SceneGraph graph) {
        int left = PuzzleScene.puzzleLeft;
        int top = PuzzleScene.puzzleTop;
        scene.attachPuzzle(graph);
        scene.retryMenu.attach(graph, left, top);
        scene.solvedMenu.attach(graph, left, top);
        scene.puzzleMenu.attach(graph, left, top);
        scene.answerMenu.attach(graph, left, top);
        scene.giveUpConfirmation.attach(graph, left, top);
        scene.hintUnlockConfirmation.attach(graph, left, top);
        scene.objects.attach(graph);
    }

    /** Release the puzzle objects, the screens and both archives. */
    void releaseScreens() {
        scene.objects.release();
        scene.answerMenu = PuzzleSetup.releaseScreen(scene.answerMenu);
        scene.puzzleMenu = PuzzleSetup.releaseScreen(scene.puzzleMenu);
        scene.solvedMenu = PuzzleSetup.releaseScreen(scene.solvedMenu);
        scene.retryMenu = PuzzleSetup.releaseScreen(scene.retryMenu);
        scene.giveUpConfirmation = PuzzleSetup.releaseScreen(scene.giveUpConfirmation);
        scene.hints.releaseScreen();
        scene.hintUnlockConfirmation = PuzzleSetup.releaseScreen(scene.hintUnlockConfirmation);
        scene.hints.releaseMarkers();
        scene.judgment.releaseSequences();
        if (scene.commonArchive != null) {
            scene.commonArchive.release();
            scene.commonArchive = null;
        }

        if (scene.puzzleArchive != null) {
            scene.puzzleArchive.release();
            scene.puzzleArchive = null;
        }
    }

    /** Release a screen if present. Return null for the caller's field. */
    static PuzzleItemGroup releaseScreen(PuzzleItemGroup screen) {
        if (screen != null) {
            screen.release();
        }

        return null;
    }

    /**
     * Dispose the archive sounds and clear the sound table.
     *
     * The three sounds from the common resources are shared. They are
     * dropped without disposal. The other sounds belong to the common
     * archive. Its release has already disposed them. The original disposes
     * them a second time here.
     */
    void releaseSounds() {
        MediaSound[] sounds = scene.sounds;
        sounds[SOUND_CONFIRM] = null;
        sounds[SOUND_CANCEL] = null;
        sounds[SOUND_CURSOR] = null;
        for (int sound = 0; sound < SOUND_COUNT; sound++) {
            if (sounds[sound] != null) {
                sounds[sound].dispose();
                sounds[sound] = null;
            }
        }
    }
}
