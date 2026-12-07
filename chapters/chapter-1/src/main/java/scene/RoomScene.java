package scene;

import c.AudioPlayer;
import c.DrawableNode;
import c.EventScript;
import c.GameCanvas;
import c.GameScene;
import c.GameStrings;
import c.ImageSprite;
import c.ResourceArchive;
import c.SceneGraph;
import com.nttdocomo.ui.Graphics;
import data.GameState;

/**
 * The room overview with its four exploration actions.
 *
 * Entering runs the room script. The script fills the exits, interactions
 * and layout in {@link GameState}. A script that reaches {@code EndScript}
 * starts its event instead of showing the room. Otherwise the player
 * chooses investigate, move, bag or map with the arrows or the 1 to 4 keys.
 * Room 100 skips this menu and opens the investigation directly.
 *
 * The room script and its resources stay loaded until another room is
 * entered.
 */
public final class RoomScene implements GameScene {
    private static final int LEFT_KEY = 1 << 16;
    private static final int RIGHT_KEY = 1 << 18;
    private static final int SELECT_KEY = 1 << 20;
    private static final int KEY_1 = 1 << 1;
    private static final int KEY_2 = 1 << 2;
    private static final int KEY_3 = 1 << 3;
    private static final int KEY_4 = 1 << 4;

    private static final int STATE_ENTERING = 0;
    // No code in chapter 1 selects this state.
    private static final int STATE_FADING_BACK_IN = 1;
    private static final int STATE_CONFIRMED = 2;
    private static final int STATE_SELECTING = 3;
    // The menu-hide timer that selects this state never starts in chapter 1.
    private static final int STATE_MENU_HIDDEN = 4;
    private static final int STATE_LEAVING = 99;

    // Action numbers come from RoomActionMenu. This extra value opens the
    // event chosen by the room script.
    private static final int ACTION_EVENT = 99;

    private static final RoomScene INSTANCE = new RoomScene();

    private int state;
    private final RoomActionMenu menu = new RoomActionMenu();
    private ImageSprite background;
    private DrawableNode[] objectSprites;
    // False when the room has no exits. The move action is then skipped.
    private boolean moveAvailable = false;
    // No chapter assigns this archive. Leaving releases it if set.
    ResourceArchive field_221;
    private int selectedAction = 0;
    private int confirmFrames = 0;
    // Nothing in chapter 1 sets this flag. The timer would hide the menu.
    private boolean menuHidePending = false;
    private int menuHideFrames = 0;
    private GameState gameState;

    private RoomScene() {
    }

    public static RoomScene getInstance() {
        return INSTANCE;
    }

    /**
     * Run the current room's script and build the room when no event starts.
     *
     * A failed script or resource load returns before any sprite is built
     * and before the fade-in starts.
     */
    @Override
    public final void enter(GameCanvas canvas) {
        SceneGraph sceneGraph = canvas.sceneGraph;
        gameState = canvas.gameState;
        canvas.setBackground(Graphics.getColorOfRGB(0, 0, 0));
        gameState.exits.clear();
        gameState.interactions.clear();
        gameState.room.clearObjects();
        gameState.interactions.clearCaptions();
        selectedAction = RoomActionMenu.ACTION_INVESTIGATE;
        state = STATE_ENTERING;

        int roomId = canvas.saveData.getRoomId();
        String[] scriptNames = new String[]{roomScriptName(roomId)};
        if (GameCanvas.loadedRoomId != roomId) {
            canvas.roomScriptArchive.release();
            if (!canvas.roomScriptArchive.load(scriptNames)) {
                return;
            }

            gameState.setRoomEntryFlag(1);
            gameState.room.setPotRandomizationEnabled(true);
        }

        byte[] scriptBytes = canvas.roomScriptArchive.data(scriptNames[0]);
        EventScript script = new EventScript();
        script.runToEnd(scriptBytes, canvas);
        if (script.ended) {
            // Room scripts stop at EndScript after choosing an event with
            // CEvent. Forget the loaded room so that its script runs again.
            GameCanvas.loadedRoomId = -1;
            script.ended = false;
            state = STATE_LEAVING;
            selectedAction = ACTION_EVENT;
            return;
        }

        moveAvailable = gameState.exits.size() != 0;
        if (GameCanvas.loadedRoomId != roomId && !loadRoomResources(canvas, script, roomId)) {
            return;
        }

        menu.createSprites();
        background = RoomBackdrop.attachBackground(canvas, sceneGraph);
        if (gameState.room.objectCount() > 0) {
            objectSprites = RoomBackdrop.attachObjects(canvas, background, RoomBackdrop.bundleName(roomId));
        }

        menu.attach(background, moveAvailable);
        menu.highlight(selectedAction, false);

        // Room 100 skips the menu and opens the investigation directly.
        if (roomId == 100) {
            state = STATE_LEAVING;
            selectedAction = RoomActionMenu.ACTION_INVESTIGATE;
        }

        if (sceneGraph.fadeState == 2) {
            sceneGraph.startFade(1);
        }

        AudioPlayer.playResumable(0, GameCanvas.commonResources.sound(script.soundResourceName), 100);
    }

    /** Return a name such as {@code room_05.dat} or {@code room_100.dat}. */
    private static String roomScriptName(int roomId) {
        if (roomId < 10) {
            return "room_".concat(GameStrings.zeroPad(roomId, 2)).concat(".dat");
        }

        return "room_".concat(String.valueOf(roomId)).concat(".dat");
    }

    /**
     * Replace the room resources with the {@code LoadData} list of the script.
     *
     * Return false when loading fails. The loaded room is then not recorded.
     * A successful load records the room and clears the last activated spot.
     */
    private boolean loadRoomResources(GameCanvas canvas, EventScript script, int roomId) {
        if (canvas.roomResources != null) {
            canvas.roomResources.release();
            gameState.room.releaseSpriteBundle();
        }

        gameState.room.resourceNames = script.dataResourceNames;
        if (gameState.room.resourceNames != null && !canvas.roomResources.load(gameState.room.resourceNames)) {
            return false;
        }

        GameCanvas.loadedRoomId = roomId;
        GameCanvas.lastActivatedSpot = -1;
        return true;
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
            case STATE_FADING_BACK_IN:
                if (sceneGraph.fadeState == 2) {
                    state = STATE_SELECTING;
                    sceneGraph.startFade(1);
                }
                break;
            case STATE_CONFIRMED:
                // Show the pressed icon for six updates before leaving.
                confirmFrames++;
                if (confirmFrames > 5) {
                    confirmFrames = 0;
                    if (selectedAction > RoomActionMenu.ACTION_MOVE) {
                        sceneGraph.startFade(0);
                    }

                    state = STATE_LEAVING;
                }
                break;
            case STATE_SELECTING:
                updateSelection(canvas);
                break;
            case STATE_LEAVING:
                queueSelectedScene(canvas, sceneGraph);
                break;
            default:
                break;
        }

        return true;
    }

    private void updateSelection(GameCanvas canvas) {
        if (menuHidePending) {
            menuHideFrames++;
            if (menuHideFrames > 20) {
                state = STATE_MENU_HIDDEN;
                menuHideFrames = 0;
                menuHidePending = false;
                menu.setVisible(false);
                return;
            }
        }

        menu.highlight(selectedAction, false);
        if (canvas.wasKeyPressed(LEFT_KEY)) {
            selectedAction--;
            if (!moveAvailable && selectedAction == RoomActionMenu.ACTION_MOVE) {
                selectedAction = RoomActionMenu.ACTION_INVESTIGATE;
            }

            if (selectedAction < RoomActionMenu.ACTION_INVESTIGATE) {
                selectedAction = RoomActionMenu.ACTION_INVESTIGATE;
            } else {
                playSound("se_018.mld");
            }
        } else if (canvas.wasKeyPressed(RIGHT_KEY)) {
            selectedAction++;
            if (!moveAvailable && selectedAction == RoomActionMenu.ACTION_MOVE) {
                selectedAction = RoomActionMenu.ACTION_BAG;
            }

            if (selectedAction > RoomActionMenu.ACTION_MAP) {
                selectedAction = RoomActionMenu.ACTION_MAP;
            } else {
                playSound("se_018.mld");
            }
        } else if (canvas.wasKeyPressed(SELECT_KEY)) {
            confirmAction();
        } else if (canvas.wasKeyPressed(KEY_1)) {
            selectedAction = RoomActionMenu.ACTION_INVESTIGATE;
            confirmAction();
        } else if (canvas.wasKeyPressed(KEY_2)) {
            if (moveAvailable) {
                selectedAction = RoomActionMenu.ACTION_MOVE;
                confirmAction();
            }
        } else if (canvas.wasKeyPressed(KEY_3)) {
            selectedAction = RoomActionMenu.ACTION_BAG;
            confirmAction();
        } else if (canvas.wasKeyPressed(KEY_4)) {
            selectedAction = RoomActionMenu.ACTION_MAP;
            confirmAction();
        }
    }

    private void confirmAction() {
        state = STATE_CONFIRMED;
        menu.highlight(selectedAction, true);
        playSound("se_011.mld");
    }

    /** Queue the selected scene. Bag and map wait for the fade-out. */
    private void queueSelectedScene(GameCanvas canvas, SceneGraph sceneGraph) {
        if (selectedAction == RoomActionMenu.ACTION_INVESTIGATE) {
            canvas.queueScene(RoomInvestigationScene.getInstance());
        }

        if (selectedAction == RoomActionMenu.ACTION_MOVE) {
            canvas.queueScene(RoomExitScene.getInstance());
        }

        if (selectedAction == RoomActionMenu.ACTION_BAG && sceneGraph.fadeState == 2) {
            canvas.queueScene(BagMenuScene.getInstance());
        }

        if (selectedAction == RoomActionMenu.ACTION_MAP && sceneGraph.fadeState == 2) {
            canvas.queueScene(MapScene.getInstance());
        }

        if (selectedAction == ACTION_EVENT) {
            canvas.gameState.setScriptContext(0);
            canvas.queueScene(EventScene.getInstance());
        }
    }

    /**
     * Detach the menu, the objects and the background from the scene.
     *
     * The room resources stay loaded for the other room scenes.
     */
    @Override
    public final void leave(GameCanvas canvas) {
        if (background == null) {
            return;
        }

        menu.detachIcons(background);
        if (objectSprites != null) {
            for (int index = 0; index < objectSprites.length; index++) {
                background.removeChild(objectSprites[index]);
                objectSprites[index] = null;
            }
        }

        menu.detachCursor(background);
        canvas.sceneGraph.removeChild(background);
        background = null;
        if (field_221 != null) {
            field_221.release();
            field_221 = null;
        }
    }

    private static void playSound(String name) {
        AudioPlayer.play(1, GameCanvas.commonResources.sound(name), 100);
    }
}
