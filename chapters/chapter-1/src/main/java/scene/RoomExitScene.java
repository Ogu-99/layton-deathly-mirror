package scene;

import c.AudioPlayer;
import c.BitmapNumber;
import c.DrawableNode;
import c.GameCanvas;
import c.GameScene;
import c.GameStrings;
import c.ImageSprite;
import c.SceneGraph;
import com.nttdocomo.ui.Graphics;
import com.nttdocomo.ui.Image;
import data.GameState;

/**
 * Exit selection over the current room.
 *
 * Each {@code addExit} entry of the room script becomes an arrow. Choosing
 * an arrow stores its destination room and returns to {@link RoomScene}.
 * That scene then loads the new room. An arrow of type 6 is the back
 * button. It returns to the current room without moving.
 */
public final class RoomExitScene implements GameScene {
    private static final int SELECT_KEY = 1 << 20;
    // The 2 key is labeled as the back button in i_back.gif.
    private static final int BACK_KEY = 1 << 2;

    private static final int STATE_ENTERING = 0;
    private static final int STATE_SELECTING = 1;
    private static final int STATE_BACK_PRESSED = 98;
    private static final int STATE_LEAVING_ROOM = 99;

    private static final int BACK_ARROW_TYPE = 6;

    private static final RoomExitScene INSTANCE = new RoomExitScene();

    private int state;
    private ImageSprite[] arrows;
    private ImageSprite backHighlight;
    private ImageSprite background;
    // Holds object sprites and then pot sprites when the room has pots.
    // Leaving detaches only the array that remains.
    private DrawableNode[] roomSprites;
    private DrawableNode[] potNumbers;
    private ImageSprite backCursor;
    private int backCursorX;
    private int backCursorY;
    // The exit slot of the back button, or -1 when the room has none.
    private int backExit;
    private int selectedExit = 0;
    private int exitCount = 0;
    private int backDelayFrames = 0;
    private int backCursorFrame = 0;
    private int blinkFrame = 0;

    private RoomExitScene() {
    }

    public static RoomExitScene getInstance() {
        return INSTANCE;
    }

    @Override
    public final void enter(GameCanvas canvas) {
        SceneGraph sceneGraph = canvas.sceneGraph;
        GameState gameState = canvas.gameState;
        selectedExit = 0;
        canvas.setBackground(Graphics.getColorOfRGB(0, 0, 0));
        state = STATE_ENTERING;
        exitCount = gameState.exits.size();
        arrows = new ImageSprite[exitCount];
        for (int exit = 0; exit < exitCount; exit++) {
            arrows[exit] = createArrow(gameState.exits.arrowType(exit));
        }

        background = RoomBackdrop.attachBackground(canvas, sceneGraph);
        if (gameState.room.objectCount() > 0) {
            // RoomScene uses the room ID alone for this name. This scene adds
            // one to the ID. The layout's cached bundle wins when RoomScene
            // has already loaded it.
            String bundleName = RoomBackdrop.bundleName(canvas.saveData.getRoomId() + 1);
            roomSprites = RoomBackdrop.attachObjects(canvas, background, bundleName);
        }

        if (gameState.room.potCount() > 0) {
            addPots(canvas);
        }

        backCursor = ImageSprite.create(GameCanvas.commonResources.image("i_cur.gif"));
        backCursor.setFlipMode(5);
        backCursor.setVisible(false);
        backExit = -1;
        placeArrows(gameState);
        canvas.method_350(0);
        updateHighlight();
    }

    /**
     * Create the arrow for an {@code addExit} arrow type.
     *
     * Type 0 uses i_move0.gif and type 5 uses i_move2.gif. Type 6 is the
     * back button. Every other type uses the upward arrow in i_move1.gif.
     * Types 2, 3 and 4 turn that arrow right, down and left.
     */
    private static ImageSprite createArrow(int arrowType) {
        ImageSprite arrow;
        if (arrowType == 5) {
            arrow = ImageSprite.create(GameCanvas.commonResources.image("i_move2.gif"));
        } else if (arrowType == BACK_ARROW_TYPE) {
            arrow = ImageSprite.create(GameCanvas.commonResources.image("i_back.gif"));
            // The left half of i_back.gif is the button label.
            arrow.setSourceRegion(0, 0, 40, 15);
        } else if (arrowType == 0) {
            arrow = ImageSprite.create(GameCanvas.commonResources.image("i_move0.gif"));
        } else {
            arrow = ImageSprite.create(GameCanvas.commonResources.image("i_move1.gif"));
            if (arrowType == 3) {
                arrow.setFlipMode(3);
            }

            if (arrowType == 4) {
                arrow.setFlipMode(4);
            }

            if (arrowType == 2) {
                arrow.setFlipMode(5);
            }
        }

        return arrow;
    }

    /**
     * Attach the visible pots and their puzzle numbers.
     *
     * No chapter 1 room script adds pots. The puzzle rows read here are
     * never assigned in this chapter. This path would fail if reached.
     */
    private void addPots(GameCanvas canvas) {
        GameState gameState = canvas.gameState;
        int potCount = gameState.room.potCount();
        String bundleName = RoomBackdrop.bundleName(canvas.saveData.getRoomId());
        roomSprites = gameState.room.createPotSprites(canvas.roomResources, bundleName, 0);
        int visiblePot = 0;
        for (int pot = 0; pot < potCount; pot++) {
            if (gameState.room.potState(pot) == 0) {
                int[] position = gameState.room.potPosition(pot);
                background.addChildAt(roomSprites[visiblePot], position[0], position[1]);
                visiblePot++;
            }
        }

        potNumbers = new DrawableNode[roomSprites.length];
        int puzzleRow = gameState.room.firstPotPuzzleIndex();
        int[][] potPositions = new int[potNumbers.length][2];
        visiblePot = 0;
        for (int pot = 0; pot < potCount; pot++) {
            if (gameState.room.potState(pot) == 0) {
                potPositions[visiblePot] = gameState.room.potPosition(pot);
                visiblePot++;
            }
        }

        for (int index = 0; index < potNumbers.length; index++) {
            int puzzleId = Integer.valueOf(gameState.room.potPuzzleRows[puzzleRow][0]);
            puzzleRow = gameState.room.nextPotPuzzleIndex(puzzleRow);
            Image digitSheet = canvas.roomResources.image("save_number.gif");
            String digits = GameStrings.zeroPad(puzzleId, 3);
            potNumbers[index] = BitmapNumber.create(digitSheet, 7, 10, 10, digits);

            // Numbers alternate between two heights. The first four use the
            // upper band and later numbers use the lower band.
            int numberX = potPositions[index][0] + 3;
            if (index < 4) {
                background.addChildAt(potNumbers[index], numberX, 75 - index % 2 * 15);
            } else {
                background.addChildAt(potNumbers[index], numberX, 156 - index % 2 * 15);
            }
        }

        gameState.room.setPotRandomizationEnabled(false);
    }

    /** Place each arrow. The back button moves to the lower-right corner. */
    private void placeArrows(GameState gameState) {
        for (int exit = 0; exit < exitCount; exit++) {
            int[] position = gameState.exits.position(exit);
            int arrowX = position[0];
            int arrowY = position[1];
            if (gameState.exits.arrowType(exit) == BACK_ARROW_TYPE) {
                backExit = exit;
                arrowX = background.getWidth() - arrows[exit].getWidth() - 22;
                arrowY = background.getHeight() - arrows[exit].getHeight() - 9;
                arrows[exit].setPosition(arrowX, arrowY);

                // The right half of i_back.gif highlights the label.
                backHighlight = ImageSprite.create(GameCanvas.commonResources.image("i_back.gif"));
                backHighlight.setVisible(false);
                backHighlight.setSourceRegion(40, 0, 40, 15);
                background.addChildAt(backHighlight, arrowX, arrowY);
                backCursorX = arrowX - 17;
                backCursorY = arrowY + 1;
                background.addChildAt(backCursor, backCursorX, backCursorY);
            }

            background.addChildAt(arrows[exit], arrowX, arrowY);
        }
    }

    @Override
    public final boolean update(GameCanvas canvas) {
        SceneGraph sceneGraph = canvas.sceneGraph;
        switch (state) {
            case STATE_ENTERING:
                if (sceneGraph.fadeState == 0) {
                    state = STATE_SELECTING;
                }
                break;
            case STATE_SELECTING:
                updateSelection(canvas, sceneGraph);
                break;
            case STATE_BACK_PRESSED:
                // Show the pressed back button for four updates.
                backDelayFrames++;
                if (backDelayFrames > 3) {
                    backDelayFrames = 0;
                    canvas.queueScene(RoomScene.getInstance());
                }
                break;
            case STATE_LEAVING_ROOM:
                // Wait for the fade and for the confirmation sound to stop.
                if (sceneGraph.fadeState == 2 && AudioPlayer.getLastMediaEvent(1) != 1) {
                    canvas.queueScene(RoomScene.getInstance());
                }
                break;
            default:
                break;
        }

        return true;
    }

    private void updateSelection(GameCanvas canvas, SceneGraph sceneGraph) {
        int nextExit = canvas.findNextMenuItem(
            selectedExit,
            canvas.gameState.exits.navigationColumns(),
            canvas.gameState.exits.navigationRows(),
            false
        );
        if (canvas.wasKeyPressed(SELECT_KEY)) {
            if (backExit != selectedExit) {
                state = STATE_LEAVING_ROOM;
                sceneGraph.startFade(0);
                canvas.saveData.setRoomId(canvas.gameState.exits.destinationRoomId(selectedExit));
                playSound("se_011.mld");
            } else {
                // Confirming the back button returns without the delay.
                pressBackButton();
                canvas.queueScene(RoomScene.getInstance());
                playSound("se_004.mld");
            }
        } else if (canvas.wasKeyPressed(BACK_KEY)) {
            if (backExit >= 0) {
                selectedExit = backExit;
                state = STATE_BACK_PRESSED;
                playSound("se_004.mld");
                pressBackButton();
            }
        } else if (nextExit != -1) {
            selectedExit = nextExit;
            playSound("se_018.mld");
        }

        updateHighlight();
    }

    /** Detach the scene's sprites. The room resources stay loaded. */
    @Override
    public final void leave(GameCanvas canvas) {
        if (roomSprites != null) {
            for (int index = 0; index < roomSprites.length; index++) {
                background.removeChild(roomSprites[index]);
                roomSprites[index] = null;
            }
        }

        if (potNumbers != null) {
            for (int index = 0; index < potNumbers.length; index++) {
                background.removeChild(potNumbers[index]);
                potNumbers[index] = null;
            }
        }

        for (int exit = 0; exit < arrows.length; exit++) {
            background.removeChild(arrows[exit]);
            arrows[exit] = null;
        }

        background.removeChild(backHighlight);
        backHighlight = null;
        background.removeChild(backCursor);
        backCursor = null;
        canvas.sceneGraph.removeChild(background);
        background = null;
    }

    /**
     * Blink the selected arrow or show the back button's highlight and cursor.
     *
     * A selected arrow is visible for updates 1 to 9 of each 20-update cycle.
     * The back button does not blink.
     */
    private void updateHighlight() {
        if (selectedExit == backExit) {
            for (int exit = 0; exit < arrows.length; exit++) {
                arrows[exit].setVisible(true);
            }

            backCursor.setVisible(true);
            if (backExit >= 0) {
                backHighlight.setVisible(true);
            }

            GameCanvas.animateCursor(backCursor, backCursorX, backCursorY, backCursorFrame);
            backCursorFrame++;
            return;
        }

        blinkFrame++;
        if (blinkFrame < 10) {
            // The original toggled visibility before this call. That had no
            // effect because this call overrides it.
            arrows[selectedExit].setVisible(true);
        } else if (blinkFrame < 20) {
            arrows[selectedExit].setVisible(false);
        } else {
            blinkFrame = 0;
        }

        backCursor.setVisible(false);
        if (backExit >= 0) {
            arrows[backExit].setSourceRegion(0, 0, 40, 15);
            backHighlight.setVisible(false);
        }

        for (int exit = 0; exit < arrows.length; exit++) {
            if (selectedExit != exit) {
                arrows[exit].setVisible(true);
            }
        }
    }

    /** Shift the back button two pixels down and right to show a press. */
    private void pressBackButton() {
        arrows[backExit].setPosition(arrows[backExit].x + 2, arrows[backExit].y + 2);
        backHighlight.setPosition(backHighlight.x + 2, backHighlight.y + 2);
    }

    private static void playSound(String name) {
        AudioPlayer.play(1, GameCanvas.commonResources.sound(name), 100);
    }
}
