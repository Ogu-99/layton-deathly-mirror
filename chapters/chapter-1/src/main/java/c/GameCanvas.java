package c;

import data.GameSettings;
import com.nttdocomo.ui.Canvas;
import com.nttdocomo.ui.Display;
import com.nttdocomo.ui.Font;
import com.nttdocomo.ui.Graphics;
import com.nttdocomo.ui.PhoneSystem;
import data.GameState;
import data.SaveData;
import scene.StartupScene;
/**
 * The chapter's 240 by 240 drawing surface and shared game services.
 *
 * The application thread owns scene updates and drawing. DoJa delivers key
 * events to {@link #processEvent}. The loop samples them before updates.
 */
public final class GameCanvas extends Canvas implements DialogText {
    private final GameLoop loop = new GameLoop(this);
    // DoJa key events write this mask and the loop reads it without a lock.
    private int pendingKeyPresses = 0;
    private int heldKeys;
    private int pressedKeys;
    // Polls with a held key, capped at 16. Nothing in chapter 1 reads it.
    private int heldFrameCount;
    public Graphics graphics;
    public static final Font font = Font.getFont(1879049216);
    public final SceneGraph sceneGraph;
    public static final int fontAscent = font.getAscent();
    private static final GameCanvas instance = new GameCanvas();
    public static int loadedRoomId;
    public static int lastActivatedSpot;
    public static int loadedEventId;
    // Set when the phone is folded shut during a pending fold action.
    private boolean foldedDuringDeviceAction = false;
    private int gameId = 2040;
    private int serviceId = 1000;
    public SaveData saveData;
    public GameState gameState;
    public static ResourceArchive commonResources;
    long lastInputTimeMillis = System.currentTimeMillis();
    public ResourceArchive roomScriptArchive;
    public ResourceArchive roomResources;
    private VolumeIndicator volumeIndicator = null;
    // Completed phone text-input sessions. Nothing in chapter 1 reads it.
    int imeCompletionCount = 0;
    private ChoiceDialog choiceDialog = null;
    public static GameCanvas getInstance() {
        return instance;
    }

    /**
     * Return the archive progress in shared save-header byte 1.
     *
     * Zero means a new save file whose settings are not written yet. One
     * means setup began. The archive count means every archive index loaded.
     */
    public static int readArchiveProgress() {
        return Scratchpad.read(1, 1)[0];
    }

    /**
     * Store archive progress after loading reached an archive index.
     *
     * Zero is ignored. The archive count is stored as complete. Any other
     * index stores one.
     */
    public static void saveArchiveProgress(int archiveIndex) {
        if (archiveIndex == 0) {
            return;
        }

        if (archiveIndex == ResourceArchive.getArchiveRoots().length) {
            Scratchpad.writeByte(1, (byte)archiveIndex);
        } else {
            Scratchpad.writeByte(1, (byte)1);
        }
    }

    private GameCanvas() {
        this.graphics = this.getGraphics();
        this.sceneGraph = new SceneGraph(240, 240);
        this.graphics.setFont(font);
    }

    /**
     * Receive a mode number from scenes and do nothing with it.
     *
     * Callers pass 0 from the options and room scenes, 2 after common assets
     * load and 3 from event, puzzle and title scenes. The body is empty in
     * all six chapters. The meaning of the numbers is therefore unknown.
     */
    public final void method_350(int value) {
    }

    @Override
    public void paint(Graphics graphics) {
        // The frame loop draws explicitly. Host repaint callbacks do not.
    }

    @Override
    public void processEvent(int eventType, int keyCode) {
        if (MobileSiteClient.isInputBlocked() || eventType != Display.KEY_PRESSED_EVENT) {
            return;
        }

        pendingKeyPresses |= 1 << keyCode;
    }

    private void pollInput() {
        pressedKeys = pendingKeyPresses;
        pendingKeyPresses = 0;
        heldKeys = getKeypadState();
        if (heldKeys == 0) {
            heldFrameCount = 0;
            return;
        }

        if (heldFrameCount < 16) {
            heldFrameCount++;
        }

        PhoneSystem.setAttribute(0, 1);
        lastInputTimeMillis = System.currentTimeMillis();
    }

    /** Run the chapter until its host terminates the application. */
    public void runLoop() {
        loop.run();
    }

    /**
     * Schedule a scene change before the next scene update.
     *
     * Two requests can wait. The second scene enters right after the first.
     * A later request replaces the second. The first scene's {@code enter}
     * can also make the second request.
     */
    public void queueScene(GameScene scene) {
        loop.queueScene(scene);
    }

    /**
     * Return the previous frame duration in milliseconds.
     *
     * The first frame starts at zero. Transitions and long pauses use the
     * normal 50 ms duration so animations do not jump after loading.
     */
    public int getFrameDurationMillis() {
        return loop.getFrameDurationMillis();
    }

    void initializeGame() {
        Display.setCurrent(this);
        commonResources = new ResourceArchive();
        if (readArchiveProgress() == 0) {
            GameSettings.save();
            GameSettings.saveUnmutedVolume(3);
            saveArchiveProgress(1);
        } else {
            GameSettings.load();
        }

        PhoneSystem.setAttribute(0, 1);
        queueScene(StartupScene.prepare(true));
        resetInput();
        saveData = new SaveData();
        gameState = new GameState();
        saveData.startPlayTimer();
    }

    /** Update play time and return the wall-clock start of this frame. */
    long beginFrame() {
        saveData.updatePlayTime();
        long startedAtMillis = System.currentTimeMillis();
        // The original queries attributes 2 and 9 and discards the results.
        PhoneSystem.getAttribute(2);
        PhoneSystem.getAttribute(9);
        return startedAtMillis;
    }

    /** Sample input, then update the volume indicator and device action. */
    void updateInputAndServices() {
        pollInput();
        updateVolumeIndicator();
        updateDeviceAction(gameState);
    }

    private void updateVolumeIndicator() {
        if (volumeIndicator == null) {
            return;
        }

        volumeIndicator.update(this, sceneGraph, commonResources);
    }

    /** Advance vibration timing, then clear the screen and draw the scene. */
    void renderFrame() {
        VibrationController.update();
        graphics.lock();
        try {
            graphics.clearRect(0, 0, getWidth(), getHeight());
            sceneGraph.renderFrame(graphics);
            // The original requests a collection after every frame.
            System.gc();
        } finally {
            graphics.unlock(true);
        }

    }

    void updateIdleBacklight() {
        // Release the forced backlight after 29.9 s without a held key.
        if (System.currentTimeMillis() - lastInputTimeMillis >= 29900L) {
            lastInputTimeMillis = System.currentTimeMillis();
            PhoneSystem.setAttribute(0, 0);
        }

    }
    /** Clear pending presses and the sampled keypad state. */
    public final void resetInput() {
        this.pendingKeyPresses = 0;
        this.heldKeys = 0;
        this.pressedKeys = 0;
        this.heldFrameCount = 0;
    }

    /** Return whether any key in the DoJa bit mask is currently held. */
    public final boolean isKeyHeld(int keyMask) {
        return (this.heldKeys & keyMask) != 0;
    }

    /** Return whether any key in the mask was pressed in the latest poll. */
    public final boolean wasKeyPressed(int keyMask) {
        return (this.pressedKeys & keyMask) != 0;
    }

    /** Run {@link #findNextMenuItemAt} from the item at {@code index}. */
    public int findNextMenuItem(int index, int[] columns, int[] rows, boolean wrap) {
        return findNextMenuItemAt(columns[index], rows[index], columns, rows, wrap);
    }

    /**
     * Find a menu item in the direction of the latest directional key press.
     *
     * Parallel column and row arrays describe menu positions. Set {@code wrap}
     * to try the opposite edge when no item is nearby. Return -1 when no
     * directional key was pressed or no other item can be reached.
     */
    public int findNextMenuItemAt(int column, int row, int[] columns, int[] rows, boolean wrap) {
        return MenuNavigation.findNext(pressedKeys, column, row, columns, rows, wrap);
    }

    /** Move a selection arrow through its 20-frame pulse around its anchor. */
    public static void animateCursor(ImageSprite sprite, int x, int y, int frame) {
        CursorAnimation.position(sprite, x, y, frame);
    }

    /** Return the bit mask of presses captured by the latest input poll. */
    public final int getPressedKeys() {
        return this.pressedKeys;
    }

    /**
     * Restore audio and inject a press of key bit 15 before the next update.
     *
     * Input state is cleared first. The injected press replaces any other
     * pending press.
     */
    public final void resumeGame() {
        AudioPlayer.resumeChannels();
        this.resetInput();
        this.pendingKeyPresses = 32768;
        PhoneSystem.setAttribute(0, 1);
        this.lastInputTimeMillis = System.currentTimeMillis();
        System.gc();
    }

    /** Load common resources and create the volume icon. False on failure. */
    public boolean loadCommonAssets() {
        if (!commonResources.load(CommonAssets.RESOURCE_NAMES)) {
            return false;
        }

        method_350(2);
        volumeIndicator = new VolumeIndicator(sceneGraph, commonResources);
        return true;
    }

    /**
     * Reset the room ids to -1 and the save data and game state for a new
     * game. Empty room archives replace the old ones without a release call.
     */
    public final void resetForNewGame() {
        loadedRoomId = -1;
        lastActivatedSpot = -1;
        loadedEventId = -1;
        this.roomScriptArchive = new ResourceArchive();
        this.roomResources = new ResourceArchive();
        this.saveData.resetForNewGame();
        this.gameState.resetProgress();
    }

    /**
     * Count completed phone text-input sessions.
     *
     * Event type 0 marks a completed session. The other types are ignored.
     */
    @Override
    public final void processIMEEvent(int eventType, String text) {
        if (eventType != 0) {
            return;
        }

        this.imeCompletionCount++;
        if (text == null || text.equals("")) {
            return;
        }

        // The original parses the text and discards the result. A number
        // and any other text therefore have the same effect.
        try {
            Integer.valueOf(text);
        } catch (Exception ignored) {
            // Non-numeric text was accepted without a message.
        }
    }

    /** Detach the system dialog. The next poll creates a new one. */
    public final void closeSystemDialog() {
        if (this.choiceDialog != null) {
            this.sceneGraph.removeChild(this.choiceDialog);
            this.choiceDialog.releaseChoices();
            this.choiceDialog = null;
        }
    }

    /**
     * Show a numbered system dialog if needed and poll its choice.
     *
     * The dialog number is one-based in {@link DialogText#SYSTEM_DIALOGS}.
     * A dialog stays open until {@link #closeSystemDialog}. Return the
     * confirmed label, null when a message-only dialog is confirmed or an
     * empty string otherwise. While a dialog is open the number is ignored.
     */
    public final String pollSystemDialog(int dialogNumber) {
        if (this.choiceDialog == null) {
            String[] dialog = DialogText.SYSTEM_DIALOGS[dialogNumber - 1];
            this.choiceDialog = ChoiceDialog.create(dialog[0], dialog[1], dialog[2]);
            this.sceneGraph.addChild(this.choiceDialog);
        }

        return this.choiceDialog.pollChoice(this);
    }

    /**
     * Complete a pending device action requested by the room script.
     *
     * Mode 0 completes when the phone is folded shut and opened again. Mode
     * 2 completes 29.9 s after the recorded start time and clears that time.
     * Completion changes the state from pending (1) to done (2).
     */
    private void updateDeviceAction(GameState state) {
        if (state.interactions.getDeviceActionMode() == 0) {
            if (PhoneSystem.getAttribute(PhoneSystem.DEV_FOLDING) == PhoneSystem.ATTR_FOLDING_CLOSE) {
                if (state.getDeviceActionState() == 1) {
                    this.foldedDuringDeviceAction = true;
                }
            } else if (this.foldedDuringDeviceAction) {
                state.setDeviceActionState(2);
                this.foldedDuringDeviceAction = false;
            }
        }

        if (state.interactions.getDeviceActionMode() == 2
            && state.getDeviceActionState() == 1
            && System.currentTimeMillis() - state.getDeviceActionStartMillis() >= 29900L) {
            state.setDeviceActionStartMillis(0L);
            state.setDeviceActionState(2);
        }
    }

    /** Return the site game ID. Startup sets 2041 and the title reads it. */
    public final int getGameId() {
        return this.gameId;
    }

    public final void setGameId(int gameId) {
        this.gameId = gameId;
    }

    public final int getServiceId() {
        return this.serviceId;
    }

    public final void setServiceId(int serviceId) {
        this.serviceId = serviceId;
    }
}
