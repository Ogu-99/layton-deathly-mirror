package scene;

import c.AudioPlayer;
import c.DrawableNode;
import c.GameCanvas;
import c.GameScene;
import c.ImageSprite;
import c.ResourceArchive;
import c.SceneGraph;
import c.TextLabel;
import com.nttdocomo.ui.Display;
import com.nttdocomo.ui.Graphics;
import data.SaveData;

/**
 * The screen that writes the current progress to save slot 0.
 *
 * The top window summarizes the stored slot. Opened from the bag menu, the
 * screen asks for confirmation and then returns to the bag. Opened from an
 * event, it saves at once and resumes the game. The screen fades out
 * when more than one second has passed since saving began.
 */
public final class SaveScene implements GameScene {
    /** Ask before saving and return to the bag menu. */
    private static final int OPENED_FROM_BAG = 0;
    /** Save without asking and continue with the scene for the game mode. */
    private static final int OPENED_FROM_EVENT = 2;

    private static final int STATE_FADING_IN = 0;
    private static final int STATE_CHOOSING = 1;
    private static final int STATE_SAVING = 2;
    private static final int STATE_LEAVING = 99;

    private static final int CHOICE_YES = 0;
    private static final int CHOICE_NO = 1;

    /** Cursor pixel positions for the yes and no buttons. Only x changes. */
    private static final int[][] CURSOR_POSITIONS = new int[][]{{28, 143}, {124, 143}};

    private static final SaveScene INSTANCE = new SaveScene();

    /** Either {@link #OPENED_FROM_BAG} or {@link #OPENED_FROM_EVENT}. */
    private static int openedFrom = OPENED_FROM_BAG;

    private int state;
    /** A copy of slot 0 read from storage for the summary window. */
    private SaveData storedSlot;
    private ResourceArchive resources;
    /** The highlighted button. The save also uses this value as the slot. */
    private int selectedChoice = CHOICE_NO;
    private int savingElapsedMillis = 0;
    private boolean saveStarted = false;
    private DrawableNode background;
    private DrawableNode cursor;
    private DrawableNode yesButton;
    private DrawableNode yesFocus;
    private DrawableNode noButton;
    private DrawableNode noFocus;
    private TextLabel fileStatusText;
    private TextLabel solvedCountText;
    private DrawableNode questionText;
    private DrawableNode overwriteText;
    private DrawableNode savingText;
    private DrawableNode slotWindow;
    private DrawableNode promptWindow;

    private SaveScene() {
    }

    /**
     * Return the shared scene configured for its caller.
     *
     * @param mode 0 to ask first and return to the bag menu. 2 to save at
     *     once and continue as {@code GameState.getGameMode} selects.
     *     Game mode 1 resumes the event scene and 11 the startup scene.
     *     Other modes return to the room.
     */
    public static SaveScene prepare(int mode) {
        openedFrom = mode;
        return INSTANCE;
    }

    @Override
    public void enter(GameCanvas canvas) {
        SceneGraph graph = canvas.sceneGraph;
        selectedChoice = CHOICE_NO;
        savingElapsedMillis = 0;
        saveStarted = false;
        resources = new ResourceArchive();
        storedSlot = new SaveData();
        storedSlot.loadSlot(0);
        canvas.setBackground(Graphics.getColorOfRGB(0, 0, 0));
        String[] resourceNames = new String[]{"bg_hanyou.jpg", "win_savedate.gif", "win_seve.gif"};
        if (!resources.load(resourceNames)) {
            state = STATE_LEAVING;
            return;
        }

        buildWindows(graph);
        buildButtons();
        buildTexts();
        showStoredSlot();
        showChoice(selectedChoice);
        graph.startFade(1);
        state = STATE_FADING_IN;
        if (openedFrom == OPENED_FROM_EVENT) {
            selectedChoice = CHOICE_YES;
            saveStarted = true;
            saveProgress(canvas);
            storedSlot.loadSlot(0);
            showStoredSlot();
            showSavingMessage();
            state = STATE_SAVING;
        }
    }

    private void buildWindows(SceneGraph graph) {
        background = ImageSprite.create(resources.image("bg_hanyou.jpg"));
        graph.addChildAt(background, (240 - background.getWidth()) / 2, 0);
        slotWindow = ImageSprite.create(resources.image("win_savedate.gif"));
        background.addChildAt(slotWindow, (background.getWidth() - slotWindow.getWidth()) / 2, 14);
        promptWindow = ImageSprite.create(resources.image("win_seve.gif"));
        background.addChildAt(promptWindow, (background.getWidth() - promptWindow.getWidth()) / 2, 64);
        ImageSprite cursorSprite = ImageSprite.create(GameCanvas.commonResources.image("i_cur.gif"));
        cursor = cursorSprite;
        background.addChildAt(cursor, CURSOR_POSITIONS[selectedChoice][0], CURSOR_POSITIONS[selectedChoice][1]);
        cursorSprite.setFlipMode(5);
    }

    private void buildButtons() {
        yesButton = ImageSprite.create(GameCanvas.commonResources.image("yesno_btn0.gif"));
        yesFocus = ImageSprite.create(GameCanvas.commonResources.image("yesno_btn0f.gif"));
        noButton = ImageSprite.create(GameCanvas.commonResources.image("yesno_btn1.gif"));
        noFocus = ImageSprite.create(GameCanvas.commonResources.image("yesno_btn1f.gif"));

        // Both plain buttons draw behind both focused versions.
        background.addChildAt(yesButton, 38, 136);
        background.addChildAt(noButton, 134, 136);
        background.addChildAt(yesFocus, 38, 136);
        background.addChildAt(noFocus, 134, 136);
    }

    private void buildTexts() {
        // Rough English: "No save file".
        fileStatusText = TextLabel.create("セーブファイルなし");
        addCentered(fileStatusText, 26);
        // Rough English: "Puzzles solved: ○○". The count replaces this text.
        solvedCountText = TextLabel.create("解いたナゾの数○○");
        addCentered(solvedCountText, 40);

        // Rough English: "Record your progress so far?" and "The previous
        // data will be overwritten."
        TextLabel question = TextLabel.create("これまでの経過を記録しますか？");
        TextLabel overwrite = TextLabel.create("以前のデータは上書きされます。");
        background.addChildAt(question, background.getWidth() / 2, 100);
        background.addChildAt(overwrite, background.getWidth() / 2, 113);
        question.setAlignment(1);
        overwrite.setAlignment(1);
        questionText = question;
        overwriteText = overwrite;

        // Rough English: "Saving data…".
        TextLabel saving = TextLabel.create("データをセーブしています…");
        addCentered(saving, 127);
        savingText = saving;
        savingText.setVisible(false);
    }

    private void addCentered(TextLabel label, int y) {
        background.addChildAt(label, background.getWidth() / 2, y);
        label.setAlignment(1);
    }

    /** Show whether slot 0 has a player name and how many puzzles it solved. */
    private void showStoredSlot() {
        if (storedSlot.getPlayerName().equals("")) {
            // Rough English: "No save file".
            fileStatusText.setText("セーブファイルなし");
        } else {
            // Rough English: "Save file present".
            fileStatusText.setText("セーブファイルあり");
        }

        // Fullwidth numbers cover 0 through 12. A larger count throws.
        int solvedCount = storedSlot.getSolvedPuzzleCount();
        String[] fullwidthNumbers = new String[]{"０", "１", "２", "３", "４", "５", "６", "７", "８", "９", "１０", "１１", "１２"};
        // Rough English: "Puzzles solved" followed by the count.
        solvedCountText.setText("解いたナゾの数".concat(fullwidthNumbers[solvedCount]));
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
            case STATE_CHOOSING:
                updateChoosing(canvas, graph);
                break;
            case STATE_SAVING:
                updateSaving(canvas, graph);
                break;
            case STATE_LEAVING:
                if (graph.fadeState == 2) {
                    queueNextScene(canvas);
                }
                break;
            default:
                break;
        }

        return true;
    }

    private void updateChoosing(GameCanvas canvas, SceneGraph graph) {
        if (canvas.wasKeyPressed(1 << Display.KEY_LEFT)) {
            selectedChoice--;
            if (selectedChoice < CHOICE_YES) {
                selectedChoice = CHOICE_YES;
            } else {
                AudioPlayer.play(1, GameCanvas.commonResources.sound("se_018.mld"), 100, 0);
            }
        }

        if (canvas.wasKeyPressed(1 << Display.KEY_RIGHT)) {
            selectedChoice++;
            if (selectedChoice > CHOICE_NO) {
                selectedChoice = CHOICE_NO;
            } else {
                AudioPlayer.play(1, GameCanvas.commonResources.sound("se_018.mld"), 100, 0);
            }
        }

        boolean declined = false;
        if (canvas.wasKeyPressed(1 << Display.KEY_SELECT) && !saveStarted) {
            if (selectedChoice == CHOICE_YES) {
                AudioPlayer.play(1, GameCanvas.commonResources.sound("se_011.mld"), 100, 0);
                saveStarted = true;
                saveProgress(canvas);
                storedSlot.loadSlot(0);
                showStoredSlot();
                state = STATE_SAVING;
            } else {
                AudioPlayer.play(1, GameCanvas.commonResources.sound("se_004.mld"), 100, 0);

                // Shift the no button two pixels to show it pressed.
                noButton.setPosition(noButton.x + 2, noButton.y + 2);
                noFocus.setPosition(noFocus.x + 2, noFocus.y + 2);
                declined = true;
            }
        }

        showChoice(selectedChoice);
        if (declined) {
            state = STATE_LEAVING;
            graph.startFade(0);
        }
    }

    private void updateSaving(GameCanvas canvas, SceneGraph graph) {
        savingElapsedMillis += canvas.getFrameDurationMillis();
        if (savingElapsedMillis < 300) {
            // Show the yes button pressed before the saving message appears.
            yesButton.setPosition(40, 138);
            yesFocus.setPosition(40, 138);
        } else {
            showSavingMessage();
        }

        if (savingElapsedMillis > 1000) {
            state = STATE_LEAVING;
            graph.startFade(0);
        }
    }

    private void showSavingMessage() {
        yesButton.setVisible(false);
        yesFocus.setVisible(false);
        noButton.setVisible(false);
        noFocus.setVisible(false);
        questionText.setVisible(false);
        overwriteText.setVisible(false);
        cursor.setVisible(false);
        savingText.setVisible(true);
    }

    private void queueNextScene(GameCanvas canvas) {
        if (openedFrom != OPENED_FROM_EVENT) {
            canvas.queueScene(BagMenuScene.getInstance());
            return;
        }

        int gameMode = canvas.gameState.getGameMode();
        if (gameMode == 1) {
            canvas.queueScene(EventScene.getInstance());
        } else if (gameMode == 11) {
            canvas.queueScene(StartupScene.prepare(false));
        } else {
            canvas.queueScene(RoomScene.getInstance());
        }
    }

    /**
     * Write the live progress, reload it from storage and make the game
     * state share the reloaded arrays.
     *
     * The slot is {@link #selectedChoice}. Both callers set it to
     * {@link #CHOICE_YES} first. That value is also slot 0. A failed write
     * throws {@link IllegalStateException}.
     */
    private void saveProgress(GameCanvas canvas) {
        canvas.saveData.captureSceneState(canvas);
        canvas.saveData.saveSlot(selectedChoice);
        canvas.saveData.loadSlot(selectedChoice);
        canvas.gameState.restoreFromSave(canvas);
    }

    private void showChoice(int choice) {
        cursor.x = CURSOR_POSITIONS[choice][0];
        yesFocus.setVisible(false);
        noFocus.setVisible(false);
        if (choice == CHOICE_YES) {
            yesFocus.setVisible(true);
        } else {
            noFocus.setVisible(true);
        }
    }

    @Override
    public void leave(GameCanvas canvas) {
        DrawableNode[] nodes = new DrawableNode[]{
            savingText,
            overwriteText,
            questionText,
            solvedCountText,
            fileStatusText,
            noFocus,
            noButton,
            yesFocus,
            yesButton,
            cursor,
            promptWindow,
            slotWindow,
            background
        };
        for (DrawableNode node : nodes) {
            if (node != null) {
                node.detach();
            }
        }

        clearNodes();

        try {
            resources.release();
        } catch (Exception ignored) {
            // The original ignores every release failure here.
        }

        resources = null;
        storedSlot = null;
    }

    private void clearNodes() {
        background = null;
        slotWindow = null;
        promptWindow = null;
        cursor = null;
        yesButton = null;
        yesFocus = null;
        noButton = null;
        noFocus = null;
        fileStatusText = null;
        solvedCountText = null;
        questionText = null;
        overwriteText = null;
        savingText = null;
    }
}
