package scene;

import c.AudioPlayer;
import c.GameCanvas;
import c.GameScene;
import c.ResourceArchive;
import c.SceneGraph;
import com.nttdocomo.ui.Display;
import com.nttdocomo.ui.Graphics;

/**
 * Layton's bag, the menu that rooms and events open.
 *
 * The background image bag.gif is labeled "レイトンのかばん" (rough English:
 * Layton's bag).
 *
 * The bag holds four items: the mystery memos, the storeroom, the options
 * and the save screen. Left and right move between the items. Down selects
 * the close button and up returns to the previous item. Up from an item
 * focuses the title button. Pressing that button asks whether to return to
 * the title.
 *
 * The 2 key closes the bag. The selection is kept while a chosen screen
 * is open. Closing the bag or leaving for the title resets it.
 */
public final class BagMenuScene implements GameScene {
    private static final int STATE_FADING_IN = 0;
    private static final int STATE_PRESSED = 1;
    private static final int STATE_CHOOSING = 2;
    private static final int STATE_TITLE_DIALOG = 4;
    private static final int STATE_LEAVING = 99;

    static final int ITEM_MEMOS = 0;
    static final int ITEM_STOREROOM = 1;
    static final int ITEM_OPTIONS = 2;
    static final int ITEM_SAVE = 3;
    static final int ITEM_COUNT = 4;
    /** The close button. It is the selection value after the items. */
    static final int CLOSE = 4;
    /** The destination after the title dialog's "yes". */
    private static final int TITLE = 5;

    private static final BagMenuScene INSTANCE = new BagMenuScene();

    private final BagMenuView view = new BagMenuView();
    private ResourceArchive resources;
    /** True when the storeroom is solved. The bag then shows i_bag_mono4..6. */
    private boolean alternateStoreroomIcons;
    private int state;
    /** True when up has moved the focus from the items to the title button. */
    private boolean titleButtonFocused = false;
    /** True when the next entry returns from a screen that the bag opened. */
    private boolean returningFromItem = false;
    /** One of the {@code ITEM_} values or {@link #CLOSE}. */
    private int selection;
    /** The selection to restore on the next return from an item screen. */
    private int rememberedSelection;
    /** The item selected before down moved to the close button. */
    private int selectionBeforeClose;
    /** The selection value of the screen to open, or {@link #TITLE}. */
    private int destination;
    private int pressedFrames;
    /** Time that the title button has shown pressed. */
    private int titleButtonDelayMillis;

    private BagMenuScene() {
    }

    /** Return the shared bag menu. */
    public static BagMenuScene getInstance() {
        return INSTANCE;
    }

    @Override
    public void enter(GameCanvas canvas) {
        alternateStoreroomIcons = canvas.saveData.getStoreroom().getSolvedState() == 3;
        SceneGraph graph = canvas.sceneGraph;
        resources = new ResourceArchive();
        if (!returningFromItem) {
            rememberedSelection = ITEM_MEMOS;
        }

        titleButtonFocused = false;
        selection = rememberedSelection;
        pressedFrames = 0;
        titleButtonDelayMillis = 0;
        canvas.setBackground(Graphics.getColorOfRGB(0, 0, 0));
        if (!resources.load(BagMenuView.resourceNames())) {
            destination = CLOSE;
            state = STATE_LEAVING;
            return;
        }

        state = STATE_FADING_IN;
        view.build(canvas, graph, resources, alternateStoreroomIcons);
        view.showSelection(selection, false);
        if (alternateStoreroomIcons) {
            view.showAlternateStoreroom(selection, titleButtonFocused, false);
        }

        graph.startFade(1);
    }

    @Override
    public boolean update(GameCanvas canvas) {
        SceneGraph graph = canvas.sceneGraph;
        switch (state) {
            case STATE_FADING_IN:
                if (graph.fadeState == 0) {
                    state = STATE_CHOOSING;
                }
                break;
            case STATE_PRESSED:
                // Keep the pressed icon on screen for six frames.
                pressedFrames++;
                if (pressedFrames > 5) {
                    pressedFrames = 0;
                    graph.startFade(0);
                    state = STATE_LEAVING;
                }
                break;
            case STATE_CHOOSING:
                updateChoosing(canvas);
                break;
            case STATE_TITLE_DIALOG:
                updateTitleDialog(canvas);
                break;
            case STATE_LEAVING:
                if (graph.fadeState == 2) {
                    queueDestination(canvas);
                }
                break;
            default:
                break;
        }

        return true;
    }

    private void updateChoosing(GameCanvas canvas) {
        // The keys are checked in this order. Several can act in one frame.
        if (canvas.wasKeyPressed(1 << Display.KEY_UP)) {
            moveUp();
        }

        if (canvas.wasKeyPressed(1 << Display.KEY_DOWN)) {
            moveDown();
        }

        if (canvas.wasKeyPressed(1 << Display.KEY_LEFT) && !titleButtonFocused) {
            moveLeft(canvas);
        }

        if (canvas.wasKeyPressed(1 << Display.KEY_RIGHT) && !titleButtonFocused) {
            moveRight(canvas);
        }

        boolean chosen = false;
        if (canvas.wasKeyPressed(1 << Display.KEY_SELECT)) {
            chosen = pressSelection();
        }

        if (canvas.wasKeyPressed(1 << Display.KEY_2)) {
            selection = CLOSE;
            destination = CLOSE;
            playSound("se_004.mld");
            titleButtonFocused = false;
            chosen = true;
        }

        view.showSelection(selection, false);
        if (alternateStoreroomIcons) {
            view.showAlternateStoreroom(selection, titleButtonFocused, false);
        }

        view.showTitleButtonFocus(titleButtonFocused);
        advanceTitleButtonDelay(canvas);
        if (chosen) {
            state = STATE_PRESSED;
            view.showSelection(selection, true);
            if (alternateStoreroomIcons) {
                view.showAlternateStoreroom(selection, titleButtonFocused, true);
            }
        }
    }

    private void moveUp() {
        if (selection == CLOSE) {
            selection = selectionBeforeClose;
            playSound("se_018.mld");
            return;
        }

        if (!titleButtonFocused) {
            playSound("se_018.mld");
        }

        titleButtonFocused = true;
    }

    private void moveDown() {
        if (titleButtonFocused) {
            playSound("se_018.mld");
            titleButtonFocused = false;
            return;
        }

        if (selection != CLOSE) {
            playSound("se_018.mld");
            selectionBeforeClose = selection;
        }

        selection = CLOSE;
    }

    private void moveLeft(GameCanvas canvas) {
        // A storeroom status of 0 shows a locked icon. Movement skips it.
        if (selection == ITEM_OPTIONS && canvas.saveData.getStoreroom().getMenuState() == 0) {
            selection -= 2;
            playSound("se_018.mld");
        } else if (selection != CLOSE) {
            selection--;
            if (selection < ITEM_MEMOS) {
                selection = ITEM_MEMOS;
            } else {
                playSound("se_018.mld");
            }
        }
    }

    private void moveRight(GameCanvas canvas) {
        if (selection == ITEM_MEMOS && canvas.saveData.getStoreroom().getMenuState() == 0) {
            selection += 2;
            playSound("se_018.mld");
        } else if (selection != CLOSE) {
            selection++;
            if (selection > ITEM_SAVE) {
                selection = ITEM_SAVE;
            } else {
                playSound("se_018.mld");
            }
        }
    }

    /**
     * Choose the selection, or press the focused title button once.
     *
     * @return true when the bag should leave for the selection
     */
    private boolean pressSelection() {
        if (!titleButtonFocused) {
            destination = selection;
            if (selection != CLOSE) {
                playSound("se_011.mld");
            } else {
                playSound("se_004.mld");
            }

            return true;
        }

        if (view.titleButtonOffset() == 0) {
            playSound("se_011.mld");
            view.shiftTitleButton(2);
        }

        return false;
    }

    /**
     * Open the title dialog once the title button has shown pressed for more
     * than 300 milliseconds. The button then returns to rest.
     */
    private void advanceTitleButtonDelay(GameCanvas canvas) {
        if (view.titleButtonOffset() != 2) {
            return;
        }

        titleButtonDelayMillis += canvas.getFrameDurationMillis();
        if (titleButtonDelayMillis > 300) {
            titleButtonDelayMillis = 0;
            view.titleDialog().show();
            state = STATE_TITLE_DIALOG;
            view.shiftTitleButton(-2);
        }
    }

    private void updateTitleDialog(GameCanvas canvas) {
        int answer = view.titleDialog().update(canvas);
        if (answer == TitleReturnDialog.ANSWERED_YES) {
            destination = TITLE;
            state = STATE_PRESSED;
        } else if (answer == TitleReturnDialog.ANSWERED_NO) {
            state = STATE_CHOOSING;
        }
    }

    private void queueDestination(GameCanvas canvas) {
        switch (destination) {
            case ITEM_MEMOS:
                returningFromItem = true;
                canvas.queueScene(MemoListScene.prepare(1));
                break;
            case ITEM_STOREROOM:
                returningFromItem = true;
                canvas.queueScene(StoreroomScene.getInstance());
                break;
            case ITEM_OPTIONS:
                returningFromItem = true;
                canvas.queueScene(OptionsScene.prepare(getInstance()));
                break;
            case ITEM_SAVE:
                returningFromItem = true;
                canvas.queueScene(SaveScene.prepare(0));
                break;
            case CLOSE:
                returningFromItem = false;
                canvas.queueScene(RoomScene.getInstance());
                break;
            case TITLE:
                returningFromItem = false;
                canvas.queueScene(TitleScene.getInstance());
                break;
            default:
                returningFromItem = false;
                canvas.queueScene(RoomScene.getInstance());
                // Rough English: "Exception value measurement:". The
                // original builds this debug text and discards it.
                new StringBuffer().append("例外数値計測:").append(destination).toString();
        }
    }

    private static void playSound(String name) {
        AudioPlayer.play(1, GameCanvas.commonResources.sound(name), 100, 0);
    }

    @Override
    public void leave(GameCanvas canvas) {
        rememberedSelection = selection;
        view.release(canvas.sceneGraph);

        try {
            resources.release();
        } catch (Exception ignored) {
            // The original ignores every release failure here.
        }

        resources = null;
    }
}
