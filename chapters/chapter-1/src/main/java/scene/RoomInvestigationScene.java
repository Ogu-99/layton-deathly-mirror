package scene;

import c.AnimatedSprite;
import c.AudioPlayer;
import c.DrawableNode;
import c.GameCanvas;
import c.GameScene;
import c.ImageSprite;
import c.SceneGraph;
import data.GameState;
import data.RoomInteractions;

/**
 * Investigation of the interactive spots in the current room.
 *
 * The player moves a magnifying glass between the spots that the room
 * script adds with {@code addEvent}. A caption spot shows a remark in a
 * small window. An event spot plays a short marker animation and then
 * opens {@link EventScene}. The Return spot and the 2 key go back to
 * {@link RoomScene}.
 */
public final class RoomInvestigationScene implements GameScene {
    private static final int SELECT_KEY = 1 << 20;
    // The 2 key is labeled as the back button in i_back.gif.
    private static final int BACK_KEY = 1 << 2;

    private static final int STATE_ENTERING = 0;
    private static final int STATE_SELECTING = 1;
    private static final int STATE_CAPTION = 2;
    private static final int STATE_MARKER = 3;
    // Only the pot branch selects this state. No update handles it.
    private static final int STATE_POT = 4;
    private static final int STATE_EVENT_BLOCKED = 97;
    private static final int STATE_FADING_OUT = 98;
    private static final int STATE_LEAVING = 99;

    // Interaction kinds from addEvent, Return and addPot. Kind 3 behaves
    // like kind 0 here. Kind 4 is the device action. It has no action in
    // this scene.
    private static final int KIND_RETURN = -1;
    private static final int KIND_EVENT = 0;
    private static final int KIND_CAPTION = 1;
    // A spot that shows hakken.gif ("discovery") before its event.
    private static final int KIND_DISCOVERY = 5;
    private static final int KIND_POT_STATE_0 = 100;
    private static final int KIND_POT_STATE_1 = 101;

    // Bit 2 of an event entry probably marks a completed event. A spot
    // cannot start an event with this bit set.
    private static final int EVENT_BLOCKED_FLAG = 2;

    private static final int DESTINATION_EVENT = 0;
    private static final int DESTINATION_ROOM = -1;

    private static final RoomInvestigationScene INSTANCE = new RoomInvestigationScene();

    private int state;
    private ImageSprite background;
    private DrawableNode[] objectSprites;
    private final SpotSelectionView selection = new SpotSelectionView();
    private final SpotCaptionWindow captionWindow = new SpotCaptionWindow();
    private final SpotMarker marker = new SpotMarker();
    // The pot branch and the blocked-event pause use field_428 to field_431.
    // No chapter assigns them. Their contents are therefore unknown.
    private DrawableNode[] field_428;
    private DrawableNode[] field_429;
    private DrawableNode[] field_430;
    private DrawableNode field_431;
    private int selectedSpot = 0;
    private int destination;
    private int activatedKind = 0;
    private int[][] spotPositions;
    private int spotCount = 0;
    // No code in chapter 1 sets this flag to true. If it were true, a
    // closed caption would start event 62.
    private boolean captionStartsEvent;
    private int blockedPauseFrames;

    private RoomInvestigationScene() {
    }

    public static RoomInvestigationScene getInstance() {
        return INSTANCE;
    }

    /**
     * Build the room view and select the spot activated last in this room.
     *
     * A room without interactions fails here because the first spot has no
     * position.
     */
    @Override
    public final void enter(GameCanvas canvas) {
        SceneGraph sceneGraph = canvas.sceneGraph;
        GameState gameState = canvas.gameState;
        destination = DESTINATION_ROOM;
        captionStartsEvent = false;
        blockedPauseFrames = 0;
        state = STATE_ENTERING;
        spotPositions = gameState.interactions.positions();
        spotCount = gameState.interactions.size();
        if (GameCanvas.lastActivatedSpot == -1) {
            selectedSpot = 0;
        } else {
            selectedSpot = GameCanvas.lastActivatedSpot;
            if (spotPositions.length <= selectedSpot) {
                selectedSpot = 0;
            }
        }

        background = RoomBackdrop.attachBackground(canvas, sceneGraph);
        if (gameState.room.objectCount() > 0) {
            // RoomScene uses the room ID alone for this name. This scene adds
            // one to the ID. The layout's cached bundle wins when RoomScene
            // has already loaded it.
            String bundleName = RoomBackdrop.bundleName(canvas.saveData.getRoomId() + 1);
            objectSprites = RoomBackdrop.attachObjects(canvas, background, bundleName);
        }

        selection.create(background, spotPositions, spotCount, selectedSpot);

        // The markers draw behind the caption window.
        captionWindow.create();
        marker.create(background);
        captionWindow.attach(background);

        gameState.setScriptContext(0);
        marker.resetMovement();
        canvas.method_350(0);
        showSelection(gameState.interactions.kind(selectedSpot));
        boolean hasReturnSpot = false;
        for (int spot = 0; spot < spotCount; spot++) {
            if (gameState.interactions.kind(spot) == KIND_RETURN) {
                hasReturnSpot = true;
                break;
            }
        }

        selection.setHasReturnSpot(hasReturnSpot);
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
                updateSelection(canvas);
                break;
            case STATE_CAPTION:
                updateCaption(canvas, sceneGraph);
                break;
            case STATE_MARKER:
                updateMarker(sceneGraph);
                break;
            case STATE_EVENT_BLOCKED:
                // Hold the selection hidden for three updates.
                blockedPauseFrames++;
                if (blockedPauseFrames > 2) {
                    blockedPauseFrames = 0;
                    selection.setVisible(true);
                    state = STATE_SELECTING;
                    if (field_431 != null) {
                        field_431.setVisible(false);
                    }
                }
                break;
            case STATE_FADING_OUT:
                if (sceneGraph.fadeState == 2) {
                    state = STATE_LEAVING;
                }
                break;
            case STATE_LEAVING:
                if (destination == DESTINATION_EVENT) {
                    canvas.queueScene(EventScene.getInstance());
                } else {
                    canvas.queueScene(RoomScene.getInstance());
                }
                break;
            default:
                break;
        }

        return true;
    }

    private void updateSelection(GameCanvas canvas) {
        selection.animateBackCursor();
        RoomInteractions interactions = canvas.gameState.interactions;
        int nextSpot = canvas.findNextMenuItem(
            selectedSpot,
            interactions.navigationColumns(),
            interactions.navigationRows(),
            false
        );
        if (canvas.wasKeyPressed(SELECT_KEY)) {
            activateSpot(canvas);
        } else if (canvas.wasKeyPressed(BACK_KEY)) {
            // The 2 key does nothing in room 100.
            if (canvas.saveData.getRoomId() != 100) {
                selectedSpot = spotCount;
                state = STATE_LEAVING;
                showSelection(KIND_RETURN);
                selection.pressBackButton();
                playSound("se_004.mld");
                canvas.gameState.room.setPotRandomizationEnabled(false);
            }
        } else if (nextSpot != -1) {
            selectedSpot = nextSpot;
            showSelection(interactions.kind(selectedSpot));
            playSound("se_018.mld");
        }
    }

    private void activateSpot(GameCanvas canvas) {
        RoomInteractions interactions = canvas.gameState.interactions;
        if (interactions.kind(selectedSpot) == KIND_RETURN) {
            state = STATE_LEAVING;
            selection.pressBackButton();
            playSound("se_004.mld");
            canvas.gameState.room.setPotRandomizationEnabled(false);
            return;
        }

        activatedKind = interactions.kind(selectedSpot);
        GameCanvas.lastActivatedSpot = selectedSpot;
        int[] markerAnchor = interactions.captionPosition(selectedSpot);
        if (activatedKind == KIND_CAPTION) {
            showCaption(interactions);
        } else if (activatedKind == KIND_EVENT || activatedKind == 3 || activatedKind == KIND_POT_STATE_0) {
            if (!beginEvent(canvas)) {
                return;
            }

            marker.startEvent(markerAnchor);
            state = STATE_MARKER;
            playSound("se_011.mld");
            if (activatedKind == KIND_EVENT || activatedKind == 3) {
                canvas.sceneGraph.requestOverlayAfterFade();
            }
        } else if (activatedKind == KIND_DISCOVERY) {
            if (!beginEvent(canvas)) {
                return;
            }

            marker.startDiscovery(markerAnchor);
            state = STATE_MARKER;
            playSound("se_011.mld");
            canvas.sceneGraph.requestOverlayAfterFade();
        } else if (activatedKind == KIND_POT_STATE_1) {
            startPotAnimation(canvas);
        }
    }

    /**
     * Select the spot's event. Return false if its flags block the event.
     *
     * A blocked event plays the cancel sound and pauses with the selection
     * hidden. The current event ID stays changed in both cases.
     */
    private boolean beginEvent(GameCanvas canvas) {
        GameState gameState = canvas.gameState;
        gameState.setCurrentEventId(gameState.interactions.eventId(selectedSpot));
        if (gameState.hasEventFlags(gameState.getCurrentEventId(), EVENT_BLOCKED_FLAG)) {
            playSound("se_004.mld");
            selection.setVisible(false);
            state = STATE_EVENT_BLOCKED;
            return false;
        }

        selection.setVisible(false);
        return true;
    }

    private void showCaption(RoomInteractions interactions) {
        String caption = interactions.caption(interactions.captionIndex(selectedSpot));
        captionWindow.setContent(caption, interactions.eventId(selectedSpot));
        selection.setVisible(false);
        captionWindow.fadeIn();
        state = STATE_CAPTION;
        playSound("se_011.mld");
    }

    /**
     * Start the pot animation for an addPot spot with state 1.
     *
     * No chapter 1 script adds pots. The sprites used here are never
     * assigned in this chapter. This path would fail if reached.
     */
    private void startPotAnimation(GameCanvas canvas) {
        state = STATE_POT;
        field_428[0].setVisible(false);
        field_428[1].setVisible(true);
        for (int index = 0; index < field_430.length; index++) {
            field_430[index].setVisible(true);
            ((AnimatedSprite)field_430[index]).setPlayback(258);
        }

        for (int index = 0; index < objectSprites.length; index++) {
            objectSprites[index].startTimedFade(0, 5);
            field_429[index].startTimedFade(0, 5);
        }

        AudioPlayer.play(1, canvas.roomResources.sound("se_046.mld"), 100);
        AudioPlayer.play(2, canvas.roomResources.sound("se_047.mld"), 100);
    }

    private void updateCaption(GameCanvas canvas, SceneGraph sceneGraph) {
        if (!canvas.wasKeyPressed(SELECT_KEY)) {
            return;
        }

        captionWindow.fadeOut();
        if (captionStartsEvent) {
            canvas.gameState.setCurrentEventId(62);
            destination = DESTINATION_EVENT;
            state = STATE_FADING_OUT;
            sceneGraph.startFade(0);
        } else {
            selection.setVisible(true);
            state = STATE_SELECTING;
        }
    }

    /**
     * Move the marker away and back, then fade out to the event.
     *
     * The discovery marker stays visible. A kind 100 pot spot hides its
     * marker but never leaves this state.
     */
    private void updateMarker(SceneGraph sceneGraph) {
        if (!marker.advance()) {
            return;
        }

        if (activatedKind != KIND_DISCOVERY) {
            marker.hide();
        }

        if (activatedKind == KIND_EVENT || activatedKind == 3 || activatedKind == KIND_DISCOVERY) {
            sceneGraph.startFade(0);
            destination = DESTINATION_EVENT;
            state = STATE_FADING_OUT;
        }
    }

    /** Detach the scene's sprites. The room resources stay loaded. */
    @Override
    public final void leave(GameCanvas canvas) {
        captionWindow.detach(background);
        selection.detach(background);
        marker.detach(background);
        if (objectSprites != null) {
            for (int index = 0; index < objectSprites.length; index++) {
                background.removeChild(objectSprites[index]);
                objectSprites[index] = null;
            }
        }

        canvas.sceneGraph.removeChild(background);
        background = null;
        marker.forgetMovingMarker();
    }

    /** Highlight the back button for kind -1 or else the selected spot. */
    private void showSelection(int kind) {
        if (kind == KIND_RETURN) {
            selection.selectBackButton();
        } else {
            selection.selectSpot(spotPositions[selectedSpot]);
        }
    }

    private static void playSound(String name) {
        AudioPlayer.play(1, GameCanvas.commonResources.sound(name), 100);
    }
}
