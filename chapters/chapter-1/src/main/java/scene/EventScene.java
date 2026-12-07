package scene;

import c.EventScript;
import c.GameCanvas;
import c.GameScene;
import c.GameStrings;
import c.ImageSprite;
import c.ResourceArchive;
import c.SceneGraph;

/**
 * Plays the current event script with characters, dialogue and windows.
 * <p>
 * The scene runs one script command per update. A command that needs time
 * switches the scene to a state for its presentation. Fades, waits,
 * dialogue pages and information windows are examples. The scene returns
 * to running commands afterward. EndScript or the end of the script leaves
 * the event according to the game mode that the script set.
 * <p>
 * The scene is a singleton. The script archive of the last event stays
 * loaded after exit. Entering the same event again skips that load.
 */
public final class EventScene implements GameScene {
    static final int STATE_WAIT = 2;
    static final int STATE_RUN_COMMANDS = 3;
    static final int STATE_PLAY_MOVIE = 4;
    static final int STATE_SHAKE = 6;
    static final int STATE_SCREEN_FADE = 7;
    static final int STATE_KEY_WAIT = 8;
    static final int STATE_FADE_TO_FINISH = 9;
    static final int STATE_DIALOGUE_OPENING = 10;
    static final int STATE_DIALOGUE_CLOSING = 11;
    static final int STATE_DIALOGUE = 12;
    static final int STATE_SHAKE_ALL = 13;
    static final int STATE_INFO_OPENING = 20;
    static final int STATE_INFO_CLOSING = 21;
    static final int STATE_INFO_INPUT = 22;

    /** No command or state enters name entry in this chapter. */
    static final int STATE_NAME_ENTRY = 50;
    static final int STATE_CHOICE = 70;
    static final int STATE_CHOICE_CLOSING = 75;
    static final int STATE_FINISH = 99;

    /** The memo tutorial event that replaces the first kind-10 window. */
    static final int MEMO_EVENT_ID = 100;

    private static final int CONFIRM_KEY = 1 << 20;

    private static final EventScene instance = new EventScene();

    private int state;
    private int previousState;
    private final EventBackdrop backdrop = new EventBackdrop();
    private final EventSprites sprites = new EventSprites();
    private final EventShake shake = new EventShake();
    private final EventDialogue dialogue = new EventDialogue();
    private final EventInfoWindow infoWindow = new EventInfoWindow();
    private final EventChoiceMenu choiceMenu = new EventChoiceMenu();
    private final EventNameEntry nameEntry = new EventNameEntry();
    private final EventCommands commands =
        new EventCommands(this.backdrop, this.sprites, this.shake, this.dialogue, this.infoWindow, this.choiceMenu);

    private EventScript script;
    private byte[] scriptData;
    private int scriptOffset = 0;

    /** Holds {@code event_NNN.dat}. It stays loaded between entries. */
    private final ResourceArchive scriptResources = new ResourceArchive();

    /** Window images, loaded on entry and released on exit. */
    private final ResourceArchive windowResources = new ResourceArchive();
    private final String[] windowImageNames = {
        "win_small1.gif",
        "na_plate_waku.gif",
        "na_plate_name.gif",
        "intro_balloon.gif",
        "i_event4.gif"
    };

    private ImageSprite keyWaitIcon;
    private int waitElapsedFrames = 0;
    private int waitFrames = 0;

    /**
     * True until the first event script load since startup. While it is
     * true the speaker animation and page sound are off. SetBG also hides
     * the opening portraits then. It is never set back to true.
     *
     * In practice the flag is already false when the first command runs.
     * It stays true only if event 0 is entered before any load or new-game
     * reset. GameCanvas.loadedEventId starts at 0 in that case. The entry
     * then skips the load and finds no script data.
     */
    private boolean noScriptLoadedYet = true;
    private boolean released = false;

    private EventScene() {
    }

    public static EventScene getInstance() {
        return instance;
    }

    /**
     * Load the current event's script and create the scene nodes.
     *
     * A failed load returns early and leaves the scene without nodes. The
     * state is already set to run commands by then.
     */
    @Override
    public void enter(GameCanvas game) {
        this.sprites.reset();
        this.infoWindow.memoEventPending = false;
        this.setState(STATE_RUN_COMMANDS);
        game.method_350(3);
        if (!this.windowResources.load(this.windowImageNames)) {
            return;
        }

        if (!this.loadScript(game)) {
            return;
        }

        this.scriptOffset = 0;
        this.createNodes(game.sceneGraph);
    }

    /** Reuse the loaded script when the event ID has not changed. */
    private boolean loadScript(GameCanvas game) {
        int eventId = game.gameState.getCurrentEventId();
        String[] names = new String[]{"event_".concat(GameStrings.zeroPad(eventId, 3)).concat(".dat")};
        if (GameCanvas.loadedEventId != eventId) {
            this.scriptResources.release();
            System.gc();
            if (!this.scriptResources.load(names)) {
                return false;
            }

            GameCanvas.loadedEventId = eventId;
            this.noScriptLoadedYet = false;
        }

        this.scriptData = this.scriptResources.data(names[0]);
        return true;
    }

    /**
     * Add the background, mask, info window, balloon and key-wait icon to
     * the graph in that order.
     */
    private void createNodes(SceneGraph graph) {
        this.backdrop.create(graph);
        this.keyWaitIcon = ImageSprite.create(this.windowResources.image("i_event4.gif"));
        this.keyWaitIcon.startSheetAnimation(0, 0, 14, 14);
        this.keyWaitIcon.setVisible(false);
        this.infoWindow.create(graph, this.windowResources);
        this.dialogue.create(graph, this.windowResources);
        this.script = new EventScript();

        // The icon sits at x 353. That is right of the 240-pixel screen, so
        // the icon never shows.
        graph.addChildAt(this.keyWaitIcon, 353, 220);
        graph.setChildDrawOrder(this.keyWaitIcon, 0);
    }

    /** Wait, shake and ShakeALL return to the state saved here. */
    private void setState(int nextState) {
        this.previousState = this.state;
        this.state = nextState;
    }

    /** Advance the current state. Return false after a failed LoadData. */
    @Override
    public boolean update(GameCanvas game) {
        SceneGraph graph = game.sceneGraph;
        game.method_350(3);
        switch (this.state) {
            case STATE_WAIT:
                this.updateWait();
                break;
            case STATE_RUN_COMMANDS:
                return this.runNextCommand(game);
            case STATE_PLAY_MOVIE:
                if (EventExit.playMovie(game, this.script.movieFileName)) {
                    this.setState(STATE_RUN_COMMANDS);
                }
                break;
            case STATE_SHAKE:
                if (this.shake.update(this.backdrop.background(), this.sprites, this.script.targetId)) {
                    this.setState(this.previousState);
                }
                break;
            case STATE_SCREEN_FADE:
                if (graph.fadeState == 2 || graph.fadeState == 0) {
                    this.setState(STATE_RUN_COMMANDS);
                }
                break;
            case STATE_KEY_WAIT:
                this.updateKeyWait(game);
                break;
            case STATE_FADE_TO_FINISH:
                if (graph.fadeState == 2 || graph.fadeState == 0) {
                    this.setState(STATE_FINISH);
                }
                break;
            default:
                this.updatePresentation(game, graph);
        }

        return true;
    }

    private void updatePresentation(GameCanvas game, SceneGraph graph) {
        boolean animateSpeaker = !this.noScriptLoadedYet;
        switch (this.state) {
            case STATE_DIALOGUE_OPENING:
                if (this.dialogue.updateOpening(graph, this.sprites, this.script.targetId, animateSpeaker)) {
                    this.setState(STATE_DIALOGUE);
                }
                break;
            case STATE_DIALOGUE_CLOSING:
                if (this.dialogue.updateClosing()) {
                    this.setState(STATE_RUN_COMMANDS);
                }
                break;
            case STATE_DIALOGUE:
                int speakerId = this.script.targetId;
                ResourceArchive voices = this.backdrop.resources();
                if (this.dialogue.updateReading(game, this.sprites, speakerId, animateSpeaker, voices)) {
                    this.setState(STATE_DIALOGUE_CLOSING);
                }
                break;
            case STATE_SHAKE_ALL:
                if (this.shake.updateAll(this.sprites)) {
                    this.setState(this.previousState);
                }
                break;
            default:
                this.updateMenus(game, graph);
        }
    }

    private void updateMenus(GameCanvas game, SceneGraph graph) {
        switch (this.state) {
            case STATE_INFO_OPENING:
                if (this.infoWindow.updateOpening(this.windowResources)) {
                    this.setState(STATE_INFO_INPUT);
                }
                break;
            case STATE_INFO_CLOSING:
                if (this.infoWindow.updateClosing()) {
                    this.setState(STATE_RUN_COMMANDS);
                }
                break;
            case STATE_INFO_INPUT:
                this.updateInfoInput(game, graph);
                break;
            case STATE_NAME_ENTRY:
                this.nameEntry.update(game, graph);
                break;
            case STATE_CHOICE:
                if (this.choiceMenu.update(game, this.backdrop.background(), this.script)) {
                    this.setState(STATE_RUN_COMMANDS);
                }
                break;
            case STATE_CHOICE_CLOSING:
                if (this.choiceMenu.updateClosing(game, this.backdrop.background(), this.script)) {
                    this.setState(STATE_RUN_COMMANDS);
                }
                break;
            case STATE_FINISH:
                if (EventExit.finish(this, game)) {
                    this.setState(STATE_PLAY_MOVIE);
                }
                break;
            default:
                break;
        }
    }

    private void updateInfoInput(GameCanvas game, SceneGraph graph) {
        int result = EventInfoInput.update(this.infoWindow, game, graph);
        if (result == EventInfoInput.CLOSE) {
            this.setState(STATE_INFO_CLOSING);
        } else if (result == EventInfoInput.REOPEN) {
            this.setState(STATE_INFO_OPENING);
        }
    }

    /**
     * Execute one command and start its presentation.
     *
     * Failures while presenting are ignored once the command has run. They
     * leave the state unchanged.
     */
    private boolean runNextCommand(GameCanvas game) {
        if (this.scriptOffset >= this.scriptData.length) {
            this.setState(STATE_FINISH);
            return true;
        }

        this.scriptOffset = this.script.executeCommand(this.scriptData, this.scriptOffset, game);
        int nextState;
        try {
            nextState = this.commands.present(this.script, game, this.noScriptLoadedYet);
        } catch (Exception failure) {
            // The original built "[<opcode>]を実行中に例外発生:" (exception while
            // running <opcode>) with the script name and discarded it.
            return true;
        }

        if (nextState == EventCommands.LOAD_FAILED) {
            return false;
        }

        if (nextState == STATE_WAIT) {
            this.waitFrames = this.script.frameCount;
        }

        if (nextState != EventCommands.KEEP_STATE) {
            this.setState(nextState);
        }

        return true;
    }

    private void updateWait() {
        this.waitElapsedFrames++;
        if (this.waitElapsedFrames > this.waitFrames) {
            this.waitElapsedFrames = 0;
            this.setState(this.previousState);
        }
    }

    /**
     * Fade in the off-screen key-wait icon and wait for the confirm key.
     *
     * The key fades the icon out. Commands resume once that fade ends.
     */
    private void updateKeyWait(GameCanvas game) {
        if (!this.keyWaitIcon.isVisible()) {
            this.keyWaitIcon.setVisible(true);
            this.keyWaitIcon.startFade(1);
        }

        if (this.keyWaitIcon.fadeState == 2) {
            this.keyWaitIcon.setVisible(false);
            this.setState(STATE_RUN_COMMANDS);
        }

        if (this.keyWaitIcon.fadeState == 0 && game.wasKeyPressed(CONFIRM_KEY)) {
            this.keyWaitIcon.startFade(0);
        }
    }

    @Override
    public void leave(GameCanvas game) {
        this.releaseResources(game);
        this.released = false;
    }

    /**
     * Detach all nodes and release the window, LoadData, icon and choice
     * archives. The script archive stays loaded.
     *
     * Only the first call after an entry has an effect. {@link #leave} then
     * rearms the guard. A failure stops the release at that point and is
     * ignored.
     */
    void releaseResources(GameCanvas game) {
        SceneGraph graph = game.sceneGraph;
        try {
            if (this.released) {
                return;
            }

            this.released = true;
            graph.removeChild(this.keyWaitIcon);
            this.keyWaitIcon = null;
            this.infoWindow.release(graph);
            this.dialogue.release(graph);
            this.nameEntry.release(graph);
            this.choiceMenu.detach(this.backdrop.background());
            this.sprites.release(graph);
            this.backdrop.release(graph);
            this.windowResources.release();
            this.backdrop.releaseResources();
            this.infoWindow.releaseIconResources();
            this.choiceMenu.releaseResources();
            System.gc();
        } catch (Exception failure) {
            // The original built "イベントの解放で例外発生:" (exception while
            // releasing the event) and discarded it.
        }
    }
}
