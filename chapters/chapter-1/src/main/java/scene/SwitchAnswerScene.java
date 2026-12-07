package scene;

import c.AudioPlayer;
import c.GameCanvas;
import c.ImageSprite;
import c.SceneGraph;
import com.nttdocomo.ui.Image;
import java.io.DataInputStream;
import nazo.PuzzleArchive;

/**
 * A puzzle answered by setting each switch to the correct image.
 *
 * Select cycles the current switch through its images. The answer is
 * correct when every switch shows its solution image.
 */
public final class SwitchAnswerScene extends PuzzleScene {
    private static final int SELECT_KEY_MASK = 1048576;

    private ImageSprite background = null;
    private ImageSprite[] switches = null;
    private ImageSprite cursor = null;
    private SceneGraph sceneGraph = null;
    /** True from a reset until showPuzzle attaches the background again. */
    private boolean detachedByReset;
    /** Image index shown by each switch. */
    private int[] switchStates;
    private int cursorSwitch;
    private int cursorFrame;

    // Definition data read from the puzzle archive.
    private Image backgroundImage;
    private Image[][] switchImages;
    private int[] switchX;
    private int[] switchY;
    private int[] cursorFlipModes;
    private int[] cursorX;
    private int[] cursorY;
    private int[] switchRows;
    private int[] switchColumns;
    /** Image index that each switch must show. */
    private int[] solutionStates;

    /** Create an empty scene to receive a parsed puzzle definition. */
    public static SwitchAnswerScene create() {
        return new SwitchAnswerScene();
    }

    private SwitchAnswerScene() {
    }

    /** Copy the definition in {@code objects[0]}. One object is consumed. */
    @Override
    public int loadPuzzleObjects(GameCanvas canvas, Object[] objects) {
        SwitchAnswerScene definition = (SwitchAnswerScene)objects[0];
        backgroundImage = definition.backgroundImage;
        switchImages = definition.switchImages;
        switchX = definition.switchX;
        switchY = definition.switchY;
        cursorFlipModes = definition.cursorFlipModes;
        cursorX = definition.cursorX;
        cursorY = definition.cursorY;
        switchRows = definition.switchRows;
        switchColumns = definition.switchColumns;
        solutionStates = definition.solutionStates;
        return 1;
    }

    @Override
    public void updateAnswer(GameCanvas canvas) {
        String command = pollAnswerMenu(canvas);
        if (command.equals("answer")) {
            int matchingSwitches = 0;
            for (int index = 0; index < switchX.length; index++) {
                if (solutionStates[index] == switchStates[index]) {
                    matchingSwitches++;
                }
            }

            judgeAnswer(canvas, matchingSwitches == switchX.length);
            return;
        }

        if (command.equals("reset")) {
            resetAnswer();
            showPuzzle();
            beginAnswer();
        } else if (command.equals("pre_return") || command.equals("return")) {
            cursor.setVisible(false);
        } else if (canvas.wasKeyPressed(SELECT_KEY_MASK)) {
            cycleCurrentSwitch();
        } else {
            moveCursor(canvas);
        }

        // The cursor animates even while the answer menu has the input.
        GameCanvas.animateCursor(cursor, cursorX[cursorSwitch], cursorY[cursorSwitch], cursorFrame);
        cursorFrame++;
    }

    private void cycleCurrentSwitch() {
        switchStates[cursorSwitch]++;
        if (switchStates[cursorSwitch] >= switchImages[cursorSwitch].length) {
            switchStates[cursorSwitch] = 0;
        }

        switches[cursorSwitch].setImage(switchImages[cursorSwitch][switchStates[cursorSwitch]]);
        AudioPlayer.play(1, super.sounds[1], 100);
    }

    private void moveCursor(GameCanvas canvas) {
        int nextSwitch = canvas.findNextMenuItem(cursorSwitch, switchColumns, switchRows, false);
        if (nextSwitch == -1) {
            return;
        }

        cursorSwitch = nextSwitch;
        cursor.setPosition(cursorX[cursorSwitch], cursorY[cursorSwitch]);
        cursor.setFlipMode(cursorFlipModes[cursorSwitch]);
        AudioPlayer.play(1, super.sounds[8], 100);
        cursorFrame = 0;
    }

    @Override
    public void attachPuzzle(SceneGraph graph) {
        sceneGraph = graph;
        if (background == null) {
            background = ImageSprite.create(backgroundImage);
        }

        if (switches == null) {
            switches = new ImageSprite[switchX.length];
            for (int index = 0; index < switches.length; index++) {
                switches[index] = ImageSprite.create(switchImages[index][0]);
                switches[index].setPosition(switchX[index], switchY[index]);
            }
        }

        if (cursor == null) {
            cursor = ImageSprite.create(super.cursorImage);
            cursor.setVisible(false);
        }

        sceneGraph.setVisible(true);
        detachedByReset = false;
        switchStates = new int[switchX.length];
    }

    /**
     * Detach the puzzle and show the first image of every switch. The
     * cursor returns to the switch at row 0 and column 0.
     */
    @Override
    public void resetAnswer() {
        if (sceneGraph != null) {
            sceneGraph.removeChild(background);
            for (int index = 0; index < switches.length; index++) {
                background.removeChild(switches[index]);
            }

            background.removeChild(cursor);
        }

        for (int index = 0; index < switchStates.length; index++) {
            switchStates[index] = 0;
            switches[index].setImage(switchImages[index][0]);
        }

        // The cursor starts at the switch in row 0 and column 0.
        for (int index = 0; index < switchX.length; index++) {
            if (switchRows[index] == 0 && switchColumns[index] == 0) {
                cursorSwitch = index;
                cursor.setPosition(cursorX[cursorSwitch], cursorY[cursorSwitch]);
                cursor.setFlipMode(cursorFlipModes[cursorSwitch]);
                break;
            }
        }

        cursorFrame = 0;
        detachedByReset = true;
    }

    @Override
    public void beginAnswer() {
        cursor.setVisible(true);
        background.addChild(cursor);
    }

    /** Hide the whole scene graph unless a reset has detached the puzzle. */
    @Override
    public void hidePuzzle() {
        if (!detachedByReset) {
            sceneGraph.setVisible(false);
        }
    }

    @Override
    public void showPuzzle() {
        sceneGraph.setVisible(true);
        sceneGraph.addChildAt(background, PuzzleScene.puzzleLeft, PuzzleScene.puzzleTop);
        sceneGraph.setChildDrawOrder(background, -2);
        for (int index = 0; index < switches.length; index++) {
            background.addChild(switches[index]);
        }

        detachedByReset = false;
    }

    @Override
    public void releasePuzzle() {
        if (background != null) {
            background.release();
            background = null;
        }

        if (switches != null) {
            for (int index = 0; index < switches.length; index++) {
                switches[index].release();
            }

            switches = null;
        }

        if (cursor != null) {
            cursor.release();
            cursor = null;
        }

        sceneGraph = null;
        switchStates = null;
        if (backgroundImage != null) {
            backgroundImage.dispose();
            backgroundImage = null;
        }

        if (switchImages != null) {
            for (int index = 0; index < switchImages.length; index++) {
                for (int image = 0; image < switchImages[index].length; image++) {
                    if (switchImages[index][image] != null) {
                        switchImages[index][image].dispose();
                    }
                }
            }

            switchImages = null;
        }

        switchX = null;
        switchY = null;
        cursorFlipModes = null;
        cursorX = null;
        cursorY = null;
        switchRows = null;
        switchColumns = null;
        solutionStates = null;
    }

    /**
     * Read a "switch" object: a record count that includes the header record,
     * then the background image index and one record per switch. A record
     * has an image count and image indices, the switch position, a cursor
     * flip mode and position, a menu row and column and the solution index.
     * Return null if decoding fails. The caller owns the stream.
     */
    public static Object readDefinition(PuzzleArchive archive, DataInputStream input) {
        SwitchAnswerScene definition = create();
        try {
            int recordCount = archive.readInt(input);
            int imageIndex = archive.readInt(input);
            definition.backgroundImage = archive.imageAt(imageIndex);
            int switchCount = recordCount - 1;
            definition.switchImages = new Image[switchCount][];
            definition.switchX = new int[switchCount];
            definition.switchY = new int[switchCount];
            definition.cursorFlipModes = new int[switchCount];
            definition.cursorX = new int[switchCount];
            definition.cursorY = new int[switchCount];
            definition.switchRows = new int[switchCount];
            definition.switchColumns = new int[switchCount];
            definition.solutionStates = new int[switchCount];
            for (int index = 0; index < switchCount; index++) {
                int imageCount = archive.readInt(input);
                definition.switchImages[index] = new Image[imageCount];
                for (int image = 0; image < imageCount; image++) {
                    definition.switchImages[index][image] = archive.imageAt(archive.readInt(input));
                }

                definition.switchX[index] = archive.readInt(input);
                definition.switchY[index] = archive.readInt(input);
                definition.cursorFlipModes[index] = archive.readInt(input);
                definition.cursorX[index] = archive.readInt(input);
                definition.cursorY[index] = archive.readInt(input);
                definition.switchRows[index] = archive.readInt(input);
                definition.switchColumns[index] = archive.readInt(input);
                definition.solutionStates[index] = archive.readInt(input);
            }
        } catch (Exception failure) {
            definition = null;
        }

        return definition;
    }
}
