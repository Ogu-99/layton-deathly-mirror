package scene;

import c.AudioPlayer;
import c.GameCanvas;
import c.ImageSprite;
import c.SceneGraph;
import com.nttdocomo.ui.Image;
import java.io.DataInputStream;
import java.io.IOException;
import nazo.PuzzleArchive;

/**
 * A puzzle answered by rearranging pieces among fixed slots.
 *
 * Select picks up the piece in the current slot. Select again drops it and
 * picks up any piece already there. {@link ArrangementAnswerFormat} turns
 * the slots into the answer string that is compared with the solutions.
 */
public final class ArrangementAnswerScene extends PuzzleScene {
    private static final int SELECT_KEY_MASK = 1048576;
    /** Pixels that a held piece rises above its slot. */
    private static final int HELD_PIECE_LIFT = 10;
    private static final int NO_PIECE = -1;

    private ImageSprite background = null;
    private ImageSprite[] pieces = null;
    private ImageSprite cursor = null;
    private SceneGraph sceneGraph = null;
    /** True from a reset until showPuzzle attaches the background again. */
    private boolean detachedByReset;
    private int cursorSlot;
    private int cursorFrame;
    /** Piece index in each slot, or {@code NO_PIECE}. */
    private int[] slotPieces;
    /** Piece the player holds, or {@code NO_PIECE}. */
    private int heldPiece;

    // Definition data read from the puzzle archive.
    private Image backgroundImage;
    private Image[] pieceImages;
    private int[] pieceStartSlots;
    /** Value of each piece in the answer string. */
    private int[] pieceValues;
    private int[] slotX;
    private int[] slotY;
    private int[] cursorFlipModes;
    private int[] cursorX;
    private int[] cursorY;
    private int[] slotRows;
    private int[] slotColumns;
    /** Position of each slot's field in the answer string. */
    private int[] answerPositions;
    private String[] solutions;

    /** Create an empty scene to receive a parsed puzzle definition. */
    public static ArrangementAnswerScene create() {
        return new ArrangementAnswerScene();
    }

    private ArrangementAnswerScene() {
    }

    /** Copy the definition in {@code objects[0]}. One object is consumed. */
    @Override
    public int loadPuzzleObjects(GameCanvas canvas, Object[] objects) {
        ArrangementAnswerScene definition = (ArrangementAnswerScene)objects[0];
        backgroundImage = definition.backgroundImage;
        pieceImages = definition.pieceImages;
        pieceStartSlots = definition.pieceStartSlots;
        pieceValues = definition.pieceValues;
        slotX = definition.slotX;
        slotY = definition.slotY;
        cursorFlipModes = definition.cursorFlipModes;
        cursorX = definition.cursorX;
        cursorY = definition.cursorY;
        slotRows = definition.slotRows;
        slotColumns = definition.slotColumns;
        answerPositions = definition.answerPositions;
        solutions = definition.solutions;
        return 1;
    }

    @Override
    public void beginAnswer() {
        cursor.setVisible(true);
        background.addChild(cursor);
    }

    @Override
    public void updateAnswer(GameCanvas canvas) {
        String command = pollAnswerMenu(canvas);
        if (command.equals("answer")) {
            submitAnswer(canvas);
        } else if (command.equals("pre_return") || command.equals("return")) {
            cursor.setVisible(false);
        } else if (command.equals("reset")) {
            resetAnswer();
            showPuzzle();
            beginAnswer();
        } else {
            if (canvas.wasKeyPressed(SELECT_KEY_MASK)) {
                pickUpOrDrop();
            } else {
                moveCursor(canvas);
            }

            if (heldPiece == NO_PIECE) {
                GameCanvas.animateCursor(cursor, cursorX[cursorSlot], cursorY[cursorSlot], cursorFrame);
                cursorFrame++;
            }
        }
    }

    private void pickUpOrDrop() {
        if (heldPiece == NO_PIECE) {
            if (slotPieces[cursorSlot] != NO_PIECE) {
                heldPiece = slotPieces[cursorSlot];
                liftHeldPiece();
                cursor.y = cursorY[cursorSlot];
                slotPieces[cursorSlot] = NO_PIECE;
                AudioPlayer.play(1, super.sounds[1], 100);
                cursorFrame = 0;
            }
            return;
        }

        if (slotPieces[cursorSlot] != NO_PIECE) {
            int previousPiece = slotPieces[cursorSlot];
            placeHeldPiece();
            heldPiece = previousPiece;
            liftHeldPiece();
        } else {
            placeHeldPiece();
            heldPiece = NO_PIECE;
        }

        AudioPlayer.play(1, super.sounds[1], 100);
    }

    /** Raise the held piece. Draw order 1 puts it second from the front. */
    private void liftHeldPiece() {
        pieces[heldPiece].y = slotY[cursorSlot] - HELD_PIECE_LIFT;
        background.setChildDrawOrder(pieces[heldPiece], 1);
    }

    /** Put the held piece in the current slot. The caller updates heldPiece. */
    private void placeHeldPiece() {
        slotPieces[cursorSlot] = heldPiece;
        pieces[slotPieces[cursorSlot]].setPosition(slotX[cursorSlot], slotY[cursorSlot]);
    }

    private void moveCursor(GameCanvas canvas) {
        int nextSlot = canvas.findNextMenuItem(cursorSlot, slotColumns, slotRows, false);
        if (nextSlot == -1) {
            return;
        }

        cursorSlot = nextSlot;
        cursor.setPosition(cursorX[cursorSlot], cursorY[cursorSlot]);
        cursor.setFlipMode(cursorFlipModes[cursorSlot]);
        if (heldPiece != NO_PIECE) {
            pieces[heldPiece].setPosition(slotX[cursorSlot], slotY[cursorSlot] - HELD_PIECE_LIFT);
        }

        AudioPlayer.play(1, super.sounds[8], 100);
        cursorFrame = 0;
    }

    /**
     * Drop a held piece into an empty current slot and judge the arrangement.
     *
     * Nothing happens while the player holds a piece over an occupied slot.
     */
    private void submitAnswer(GameCanvas canvas) {
        if (heldPiece != NO_PIECE) {
            if (slotPieces[cursorSlot] != NO_PIECE) {
                return;
            }

            placeHeldPiece();
            heldPiece = NO_PIECE;
        }

        String answer = ArrangementAnswerFormat.describe(slotPieces, pieceValues, answerPositions, solutions);
        judgeAnswer(canvas, ArrangementAnswerFormat.matchesSolution(answer, solutions));
    }

    @Override
    public void attachPuzzle(SceneGraph graph) {
        sceneGraph = graph;
        if (background == null) {
            background = ImageSprite.create(backgroundImage);
        }

        if (pieces == null) {
            pieces = new ImageSprite[pieceImages.length];
            for (int piece = 0; piece < pieces.length; piece++) {
                pieces[piece] = ImageSprite.create(pieceImages[piece]);
            }
        }

        if (cursor == null) {
            cursor = ImageSprite.create(super.cursorImage);
            cursor.setVisible(false);
        }

        sceneGraph.setVisible(true);
        detachedByReset = false;
        slotPieces = new int[slotX.length];
    }

    /** Hide the whole scene graph unless a reset has detached the puzzle. */
    @Override
    public void hidePuzzle() {
        if (!detachedByReset) {
            sceneGraph.setVisible(false);
        }
    }

    /**
     * Detach the puzzle and return every piece to its start slot. The
     * arrangement stays in phases {@code PHASE_JUDGMENT_START} (4),
     * {@code PHASE_RETRY} (9) and {@code PHASE_HINTS} (11).
     */
    @Override
    public void resetAnswer() {
        if (sceneGraph != null) {
            sceneGraph.removeChild(background);
            for (int piece = 0; piece < pieces.length; piece++) {
                background.removeChild(pieces[piece]);
            }

            background.removeChild(cursor);
        }

        int puzzleState = this.getPhase();
        if (puzzleState != 9 && puzzleState != 4 && puzzleState != 11) {
            restoreStartArrangement();
        }

        detachedByReset = true;
    }

    private void restoreStartArrangement() {
        for (int slot = 0; slot < slotPieces.length; slot++) {
            slotPieces[slot] = NO_PIECE;
            for (int piece = 0; piece < pieces.length; piece++) {
                if (pieceStartSlots[piece] == slot) {
                    slotPieces[slot] = piece;
                    break;
                }
            }
        }

        for (int piece = 0; piece < pieces.length; piece++) {
            pieces[piece].setPosition(slotX[pieceStartSlots[piece]], slotY[pieceStartSlots[piece]]);
        }

        heldPiece = NO_PIECE;
        cursorFrame = 0;

        // The cursor starts at the slot in row 0 and column 0.
        for (int slot = 0; slot < slotX.length; slot++) {
            if (slotRows[slot] == 0 && slotColumns[slot] == 0) {
                cursorSlot = slot;
                cursor.setPosition(cursorX[cursorSlot], cursorY[cursorSlot]);
                cursor.setFlipMode(cursorFlipModes[cursorSlot]);
                break;
            }
        }
    }

    @Override
    public void showPuzzle() {
        sceneGraph.setVisible(true);
        sceneGraph.addChildAt(background, PuzzleScene.puzzleLeft, PuzzleScene.puzzleTop);
        sceneGraph.setChildDrawOrder(background, -2);
        for (int piece = 0; piece < pieces.length; piece++) {
            background.addChild(pieces[piece]);
        }

        // The held piece is added again to draw in front of the others.
        if (heldPiece != NO_PIECE) {
            background.addChild(pieces[heldPiece]);
        }

        detachedByReset = false;
    }

    @Override
    public void releasePuzzle() {
        if (background != null) {
            background.release();
            background = null;
        }

        if (pieces != null) {
            for (int piece = 0; piece < pieces.length; piece++) {
                pieces[piece].release();
            }

            pieces = null;
        }

        if (cursor != null) {
            cursor.release();
            cursor = null;
        }

        sceneGraph = null;
        slotPieces = null;
        if (backgroundImage != null) {
            backgroundImage.dispose();
            backgroundImage = null;
        }

        if (pieceImages != null) {
            for (int piece = 0; piece < pieceImages.length; piece++) {
                pieceImages[piece].dispose();
            }

            pieceImages = null;
        }

        pieceStartSlots = null;
        pieceValues = null;
        slotX = null;
        slotY = null;
        cursorFlipModes = null;
        cursorX = null;
        cursorY = null;
        slotRows = null;
        slotColumns = null;
        answerPositions = null;
        solutions = null;
    }

    /**
     * Read a "select" object: an ignored int, the background image index and
     * the piece, slot and solution counts. Each piece has an image index, a
     * start slot and a value. Each slot has a piece position, a cursor flip
     * mode and position, a menu row and column and an answer position.
     * The solutions follow as strings. Return null if decoding fails. The
     * caller owns the stream.
     */
    public static Object readDefinition(PuzzleArchive archive, DataInputStream input) {
        ArrangementAnswerScene definition = create();
        try {
            archive.readInt(input);
            int imageIndex = archive.readInt(input);
            definition.backgroundImage = archive.imageAt(imageIndex);
            int pieceCount = archive.readInt(input);
            int slotCount = archive.readInt(input);
            int solutionCount = archive.readInt(input);
            definition.readPieces(archive, input, pieceCount);
            definition.readSlots(archive, input, slotCount);
            definition.solutions = new String[solutionCount];
            for (int solution = 0; solution < solutionCount; solution++) {
                definition.solutions[solution] = archive.readString(input);
            }
        } catch (Exception failure) {
            definition = null;
        }

        return definition;
    }

    private void readPieces(PuzzleArchive archive, DataInputStream input, int count) throws IOException {
        pieceImages = new Image[count];
        pieceStartSlots = new int[count];
        pieceValues = new int[count];
        for (int piece = 0; piece < count; piece++) {
            pieceImages[piece] = archive.imageAt(archive.readInt(input));
            pieceStartSlots[piece] = archive.readInt(input);
            pieceValues[piece] = archive.readInt(input);
        }
    }

    private void readSlots(PuzzleArchive archive, DataInputStream input, int count) throws IOException {
        slotX = new int[count];
        slotY = new int[count];
        cursorFlipModes = new int[count];
        cursorX = new int[count];
        cursorY = new int[count];
        slotRows = new int[count];
        slotColumns = new int[count];
        answerPositions = new int[count];
        for (int slot = 0; slot < count; slot++) {
            slotX[slot] = archive.readInt(input);
            slotY[slot] = archive.readInt(input);
            cursorFlipModes[slot] = archive.readInt(input);
            cursorX[slot] = archive.readInt(input);
            cursorY[slot] = archive.readInt(input);
            slotRows[slot] = archive.readInt(input);
            slotColumns[slot] = archive.readInt(input);
            answerPositions[slot] = archive.readInt(input);
        }
    }
}
