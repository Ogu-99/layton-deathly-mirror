package scene;

import c.AudioPlayer;
import c.GameCanvas;
import c.ImageSprite;
import c.LineNode;
import c.SceneGraph;
import com.nttdocomo.ui.Image;
import java.io.DataInputStream;
import java.io.IOException;
import nazo.PuzzleArchive;

/**
 * A puzzle answered by drawing line segments between grid points.
 *
 * Select toggles the pen. With the pen down, moving between two points draws
 * the segment or erases it if it was already drawn. {@link LineSegments}
 * names the segments and checks the drawn list against the solution.
 */
public final class LineAnswerScene extends PuzzleScene {
    private static final int SELECT_KEY_MASK = 1048576;
    private static final int LEFT_KEY_MASK = 65536;
    private static final int UP_KEY_MASK = 131072;
    private static final int RIGHT_KEY_MASK = 262144;
    private static final int DOWN_KEY_MASK = 524288;

    private static final int PEN_UP = 0;
    private static final int PEN_DOWN = 1;

    private ImageSprite background = null;
    private ImageSprite cursor = null;
    /** Drawn lines, newest first. Parallel to {@link #drawnSegments}. */
    private LineNode[] lines = null;
    private SceneGraph sceneGraph = null;
    /** True from a reset until showPuzzle attaches the background again. */
    private boolean detachedByReset;
    private int penMode;
    /** Cursor y offset above a point for the raised and lowered pen. */
    private final int[] cursorOffsetsY = new int[]{-16, -11};
    private int currentPoint;
    /** Updates since the last move while the pen is up. Nothing reads it. */
    private int idleFrames;
    /** Drawn segment names, newest first. */
    private String[] drawnSegments;

    // Definition data read from the puzzle archive.
    private Image backgroundImage;
    private int[] pointX;
    private int[] pointY;
    private int[] pointRows;
    private int[] pointColumns;
    private String[] solutionSegments;
    /** Segments that the cursor can cross without drawing. */
    private String[] undrawableSegments;
    /** Segments that the cursor cannot cross. */
    private String[] blockedSegments;

    /** Create an empty scene to receive a parsed puzzle definition. */
    public static LineAnswerScene create() {
        return new LineAnswerScene();
    }

    private LineAnswerScene() {
    }

    /** Copy the definition in {@code objects[0]}. One object is consumed. */
    @Override
    public int loadPuzzleObjects(GameCanvas canvas, Object[] objects) {
        LineAnswerScene definition = (LineAnswerScene)objects[0];
        backgroundImage = definition.backgroundImage;
        pointX = definition.pointX;
        pointY = definition.pointY;
        pointRows = definition.pointRows;
        pointColumns = definition.pointColumns;
        solutionSegments = definition.solutionSegments;
        undrawableSegments = definition.undrawableSegments;
        blockedSegments = definition.blockedSegments;
        return 1;
    }

    @Override
    public void updateAnswer(GameCanvas canvas) {
        String command = pollAnswerMenu(canvas);
        if (command.equals("answer")) {
            judgeAnswer(canvas, LineSegments.matchesSolution(drawnSegments, solutionSegments));
        } else if (command.equals("pre_return") || command.equals("return")) {
            cursor.setVisible(false);
        } else if (command.equals("reset")) {
            resetAnswer();
            showPuzzle();
            beginAnswer();
        } else {
            if (canvas.wasKeyPressed(SELECT_KEY_MASK)) {
                togglePen();
            } else {
                moveWithPressedKeys(canvas.getPressedKeys());
            }

            if (penMode == PEN_UP) {
                idleFrames++;
            }
        }
    }

    private void togglePen() {
        if (penMode == PEN_UP) {
            penMode = PEN_DOWN;
        } else if (penMode == PEN_DOWN) {
            penMode = PEN_UP;
        }

        cursor.y = cursorY();
        AudioPlayer.play(1, super.sounds[1], 100);
        idleFrames = 0;
    }

    /**
     * Try each pressed direction in turn: up, down, right and left. Each try
     * starts from the point reached by the previous one.
     */
    private void moveWithPressedKeys(int pressedKeys) {
        if ((pressedKeys & UP_KEY_MASK) != 0) {
            moveTo(pointColumns[currentPoint], pointRows[currentPoint] - 1);
        }

        if ((pressedKeys & DOWN_KEY_MASK) != 0) {
            moveTo(pointColumns[currentPoint], pointRows[currentPoint] + 1);
        }

        if ((pressedKeys & RIGHT_KEY_MASK) != 0) {
            moveTo(pointColumns[currentPoint] + 1, pointRows[currentPoint]);
        }

        if ((pressedKeys & LEFT_KEY_MASK) != 0) {
            moveTo(pointColumns[currentPoint] - 1, pointRows[currentPoint]);
        }
    }

    private int cursorX() {
        return pointX[currentPoint] - 9;
    }

    private int cursorY() {
        return pointY[currentPoint] + cursorOffsetsY[penMode];
    }

    /**
     * Move to the first point at a grid position and draw or erase the
     * crossed segment while the pen is down. Do nothing if no point is
     * there or the segment is blocked.
     */
    private void moveTo(int column, int row) {
        int target = -1;
        for (int point = 0; point < pointX.length; point++) {
            if (pointRows[point] == row && pointColumns[point] == column) {
                target = point;
                break;
            }
        }

        if (target == -1) {
            return;
        }

        int first = Math.min(currentPoint, target);
        int second = currentPoint < target ? target : currentPoint;
        String segment = LineSegments.name(first, second);
        if (LineSegments.contains(blockedSegments, segment)) {
            return;
        }

        if (penMode == PEN_DOWN && !LineSegments.contains(undrawableSegments, segment)) {
            toggleSegment(segment, first, second);
        }

        AudioPlayer.play(1, super.sounds[8], 100);
        currentPoint = target;
        cursor.setPosition(cursorX(), cursorY());
        idleFrames = 0;
    }

    /** Erase a drawn segment or draw a red line behind the other children. */
    private void toggleSegment(String segment, int first, int second) {
        for (int drawn = 0; drawn < drawnSegments.length; drawn++) {
            if (drawnSegments[drawn].equals(segment)) {
                background.removeChild(lines[drawn]);
                drawnSegments = LineSegments.removeAt(drawnSegments, drawn);
                lines = removeAt(lines, drawn);
                return;
            }
        }

        drawnSegments = LineSegments.prepend(drawnSegments, segment);
        LineNode line = LineNode.create(pointX[first], pointY[first], pointX[second], pointY[second], 255, 0, 0);
        lines = prepend(lines, line);
        background.addChild(lines[0]);
        background.setChildDrawOrder(lines[0], -1);
    }

    private static LineNode[] prepend(LineNode[] values, LineNode value) {
        LineNode[] result = new LineNode[values.length + 1];
        result[0] = value;
        System.arraycopy(values, 0, result, 1, values.length);
        return result;
    }

    private static LineNode[] removeAt(LineNode[] values, int index) {
        LineNode[] result = new LineNode[values.length - 1];
        System.arraycopy(values, 0, result, 0, index);
        System.arraycopy(values, index + 1, result, index, result.length - index);
        return result;
    }

    @Override
    public void attachPuzzle(SceneGraph graph) {
        sceneGraph = graph;
        if (background == null) {
            background = ImageSprite.create(backgroundImage);
        }

        if (cursor == null) {
            cursor = ImageSprite.create(super.cursorImage);
            cursor.setVisible(false);
        }

        if (lines == null) {
            lines = new LineNode[0];
            drawnSegments = new String[0];
        }

        sceneGraph.setVisible(true);
        detachedByReset = false;
    }

    /** Hide the whole scene graph unless a reset has detached the puzzle. */
    @Override
    public void hidePuzzle() {
        if (!detachedByReset) {
            sceneGraph.setVisible(false);
        }
    }

    /**
     * Detach the puzzle and erase every line. The pen lifts and the cursor
     * returns to the point at row 0 and column 0.
     */
    @Override
    public void resetAnswer() {
        if (sceneGraph != null) {
            sceneGraph.removeChild(background);
            background.removeChild(cursor);
            if (lines != null) {
                for (int line = 0; line < lines.length; line++) {
                    background.removeChild(lines[line]);
                }

                lines = new LineNode[0];
            }
        }

        penMode = PEN_UP;
        idleFrames = 0;

        // The cursor starts at the point in row 0 and column 0.
        for (int point = 0; point < pointX.length; point++) {
            if (pointRows[point] == 0 && pointColumns[point] == 0) {
                currentPoint = point;
                cursor.setPosition(cursorX(), cursorY());
                cursor.setFlipMode(2);
                break;
            }
        }

        if (drawnSegments != null) {
            drawnSegments = new String[0];
        }

        detachedByReset = true;
    }

    @Override
    public void showPuzzle() {
        sceneGraph.setVisible(true);
        sceneGraph.addChildAt(background, PuzzleScene.puzzleLeft, PuzzleScene.puzzleTop);
        sceneGraph.setChildDrawOrder(background, -2);
        detachedByReset = false;
    }

    @Override
    public void beginAnswer() {
        cursor.setVisible(true);
        background.addChild(cursor);
    }

    /**
     * Release the sprites and the background image and drop the definition.
     * The undrawable and blocked segment lists are not cleared.
     */
    @Override
    public void releasePuzzle() {
        if (background != null) {
            background.release();
            background = null;
        }

        if (cursor != null) {
            cursor.release();
            cursor = null;
        }

        lines = null;
        sceneGraph = null;
        drawnSegments = null;
        if (backgroundImage != null) {
            backgroundImage.dispose();
            backgroundImage = null;
        }

        pointX = null;
        pointY = null;
        pointRows = null;
        pointColumns = null;
        solutionSegments = null;
    }

    /**
     * Read a "line" object: an ignored int, the background image index and
     * the point, solution, undrawable and blocked segment counts. Each point
     * has x, y, a grid row and a grid column. The segment lists follow as
     * strings. Return null if decoding fails. The caller owns the stream.
     */
    public static Object readDefinition(PuzzleArchive archive, DataInputStream input) {
        LineAnswerScene definition = create();
        try {
            archive.readInt(input);
            int imageIndex = archive.readInt(input);
            definition.backgroundImage = archive.imageAt(imageIndex);
            int pointCount = archive.readInt(input);
            int solutionCount = archive.readInt(input);
            int undrawableCount = archive.readInt(input);
            int blockedCount = archive.readInt(input);
            definition.pointX = new int[pointCount];
            definition.pointY = new int[pointCount];
            definition.pointRows = new int[pointCount];
            definition.pointColumns = new int[pointCount];
            for (int point = 0; point < pointCount; point++) {
                definition.pointX[point] = archive.readInt(input);
                definition.pointY[point] = archive.readInt(input);
                definition.pointRows[point] = archive.readInt(input);
                definition.pointColumns[point] = archive.readInt(input);
            }

            definition.solutionSegments = readStrings(archive, input, solutionCount);
            definition.undrawableSegments = readStrings(archive, input, undrawableCount);
            definition.blockedSegments = readStrings(archive, input, blockedCount);
        } catch (Exception failure) {
            definition = null;
        }

        return definition;
    }

    private static String[] readStrings(PuzzleArchive archive, DataInputStream input, int count) throws IOException {
        String[] values = new String[count];
        for (int index = 0; index < count; index++) {
            values[index] = archive.readString(input);
        }

        return values;
    }
}
