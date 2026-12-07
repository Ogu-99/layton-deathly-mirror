package scene;

import c.AudioPlayer;
import c.GameCanvas;
import c.GameScene;
import c.ImageSprite;
import c.MobileSiteClient;
import c.RectangleNode;
import c.ResourceArchive;
import c.SceneGraph;
import c.TextLabel;
import com.nttdocomo.ui.Graphics;
import com.nttdocomo.ui.IApplication;
import data.SaveData;

/**
 * Runs the title animation and handles the title menu.
 *
 * The intro shows the background, two white flashes, the characters and
 * the logo. It then blinks "PRESS SELECT KEY". Holding Select skips the
 * rest of the intro and fades to the menu. The menu offers New Game,
 * Continue, deduction messages, Options and the mobile site.
 */
public final class TitleScene implements GameScene {
    private static final int STATE_WAIT_FOR_FADE_IN = 0;
    private static final int STATE_MENU = 1;
    private static final int STATE_START_SELECTION = 2;
    private static final int STATE_NO_SAVE_DATA = 3;
    private static final int STATE_INTRO = 5;
    private static final int STATE_RUN_SELECTION = 99;
    private static final int STATE_DOWNLOAD_DIALOG = 555;

    private static final int MENU_NEW_GAME = 0;
    private static final int MENU_CONTINUE = 1;
    // The button reads すいりメッセージ, roughly "deduction messages".
    private static final int MENU_DEDUCTION_MESSAGES = 2;
    private static final int MENU_OPTIONS = 3;
    private static final int MENU_SITE = 4;
    private static final int MENU_ITEM_COUNT = 5;

    private static final TitleScene INSTANCE = new TitleScene();
    private int state;
    // Item i uses sprite 2i normally and sprite 2i + 1 while pressed.
    private final ImageSprite[] menuButtons = new ImageSprite[MENU_ITEM_COUNT * 2];
    private ImageSprite rightCursor;
    private ImageSprite leftCursor;
    private RectangleNode noSaveOverlay;
    private ImageSprite noSaveWindow;
    private TextLabel noSaveText;
    private ImageSprite noSaveIcon;
    private TitleArt art;
    private ResourceArchive resources;
    private int selectedItem;
    private boolean hasSaveData;
    // Nothing assigns this number, so the download dialog state stays unused.
    private int dialogNumber;
    private boolean showsChapterTitle = false;

    private TitleScene() {
    }

    public static TitleScene getInstance() {
        return INSTANCE;
    }

    @Override
    public final void enter(GameCanvas canvas) {
        SceneGraph graph = canvas.sceneGraph;
        this.resources = new ResourceArchive();
        this.hasSaveData = false;
        this.selectedItem = MENU_NEW_GAME;

        // A named save selects Continue and enables it.
        SaveData slot = new SaveData();
        slot.loadSlot(0);
        if (!slot.getPlayerName().equals("")) {
            this.selectedItem = MENU_CONTINUE;
            this.hasSaveData = true;
        }

        canvas.setBackground(Graphics.getColorOfRGB(0, 0, 0));
        this.state = STATE_INTRO;
        String[] names = new String[]{
            "title_btn_a0.gif",
            "title_btn_a1.gif",
            "title_btn_b0.gif",
            "title_btn_b1.gif",
            "title_btn_e0.gif",
            "title_btn_e1.gif",
            "title_btn_c0.gif",
            "title_btn_c1.gif",
            "btn_3.gif",
            "bg_title.jpg",
            "bg_title_chara.gif",
            "bg_title2.gif",
            "title_btn_a0.gif",
            "kenri.gif",
            "bg_001.mld"
        };

        // Entry 12 is a placeholder until a chapter title image replaces it.
        this.showsChapterTitle = false;
        int gameId = canvas.getGameId();
        if (gameId != 2040) {
            this.showsChapterTitle = true;
            names[12] = "font_title" + (gameId - 2040) + ".gif";
        }

        if (!this.resources.load(names)) {
            this.state = STATE_RUN_SELECTION;
            return;
        }

        this.createMenuSprites(names);
        this.art = new TitleArt(canvas, graph, this.resources, names, this.showsChapterTitle);
        this.addMenu(graph);
        this.createNoSaveWindow(graph);
        AudioPlayer.playResumable(0, this.resources.sound("bg_001.mld"), 100, 0);
    }

    private void createMenuSprites(String[] names) {
        for (int index = 0; index < 8; index++) {
            this.menuButtons[index] = ImageSprite.create(this.resources.image(names[index]));
        }

        // The site button image holds its normal and pressed halves.
        ImageSprite siteButton = ImageSprite.create(this.resources.image(names[8]));
        siteButton.setSourceRegion(0, 0, siteButton.getWidth() / 2, siteButton.getHeight());
        this.menuButtons[8] = siteButton;
        ImageSprite pressedSiteButton = ImageSprite.create(this.resources.image(names[8]));
        int halfWidth = pressedSiteButton.getWidth() / 2;
        pressedSiteButton.setSourceRegion(halfWidth, 0, halfWidth, pressedSiteButton.getHeight());
        this.menuButtons[9] = pressedSiteButton;

        this.rightCursor = ImageSprite.create(GameCanvas.commonResources.image("i_cur.gif"));
        this.rightCursor.setFlipMode(4);
        this.leftCursor = ImageSprite.copyImagePlacement(this.rightCursor);
        this.leftCursor.setFlipMode(5);
        this.rightCursor.setVisible(false);
        this.leftCursor.setVisible(false);
    }

    /** Attach hidden menu buttons in 19-pixel rows and the two cursors. */
    private void addMenu(SceneGraph graph) {
        for (int item = 0; item < MENU_ITEM_COUNT; item++) {
            ImageSprite normal = this.menuButtons[item * 2];
            ImageSprite pressed = this.menuButtons[item * 2 + 1];
            this.art.background.addChildAt(normal, (240 - normal.getWidth()) / 2, 94 + item * 19);
            this.art.background.addChildAt(pressed, (240 - pressed.getWidth()) / 2, 94 + item * 19);
            normal.setVisible(false);
            pressed.setVisible(false);
        }

        // Starting position only. update() repositions the cursors each frame.
        int cursorY = 30 + 30 * this.selectedItem;
        graph.addChildAt(this.leftCursor, (240 - this.leftCursor.getWidth()) / 2 - 70, cursorY);
        graph.addChildAt(this.rightCursor, (240 - this.rightCursor.getWidth()) / 2 + 70, cursorY);
    }

    private void createNoSaveWindow(SceneGraph graph) {
        this.noSaveOverlay = RectangleNode.create(240, 240, 1, 255, 255, 255, 128);
        this.noSaveWindow = ImageSprite.create(GameCanvas.commonResources.image("win_small1.gif"));
        this.noSaveIcon = ImageSprite.create(GameCanvas.commonResources.image("i_event4.gif"));
        // Rough English: "There is no save data..."
        this.noSaveText = TextLabel.create("セーブデータがありません…。");
        graph.addChildAt(this.noSaveOverlay, (240 - this.noSaveOverlay.getWidth()) / 2, 0);
        this.noSaveOverlay.addChildAt(this.noSaveWindow, (240 - this.noSaveWindow.getWidth()) / 2, 70);
        this.noSaveOverlay.addChildAt(this.noSaveIcon, 205, 133);

        int textX = (this.noSaveWindow.getWidth() - this.noSaveText.getWidth()) / 2;
        int textY = (this.noSaveWindow.getHeight() - this.noSaveText.getHeight()) / 2;
        this.noSaveWindow.addChildAt(this.noSaveText, textX, textY);
        this.noSaveIcon.startSheetAnimation(0, 0, this.noSaveIcon.getWidth() / 2, this.noSaveIcon.getHeight());
        this.noSaveIcon.setAnimationTiming(1, 3);
        this.noSaveOverlay.setVisible(false);
    }

    @Override
    public final boolean update(GameCanvas canvas) {
        SceneGraph graph = canvas.sceneGraph;
        // A failed resource load leaves these sprites null. The original
        // then throws here as well.
        ImageSprite selectedButton = this.menuButtons[this.selectedItem * 2];
        int cursorY = 95 + this.selectedItem * 19;
        this.rightCursor.setPosition(selectedButton.x + selectedButton.getWidth() + 1, cursorY);
        this.leftCursor.setPosition(selectedButton.x - 9, cursorY);
        switch (this.state) {
            case STATE_WAIT_FOR_FADE_IN:
                if (graph.fadeState == 0) {
                    this.state = STATE_MENU;
                }
                break;
            case STATE_MENU:
                this.updateMenu(canvas);
                break;
            case STATE_START_SELECTION:
                this.state = STATE_RUN_SELECTION;
                graph.startFade(0);
                break;
            case STATE_NO_SAVE_DATA:
                this.noSaveOverlay.setVisible(true);
                if (canvas.wasKeyPressed(1048576)) {
                    AudioPlayer.play(1, GameCanvas.commonResources.sound("se_004.mld"), 100, 0);
                    this.noSaveOverlay.setVisible(false);
                    this.setSelectedButtonPressed(false);
                    this.state = STATE_MENU;
                }
                break;
            case STATE_INTRO:
                this.art.advance(canvas, graph);
                if (this.art.updateSkip(canvas, graph)) {
                    this.showMenu();
                }
                break;
            case STATE_RUN_SELECTION:
                if (graph.fadeState == 2) {
                    this.runSelection(canvas);
                }
                break;
            case STATE_DOWNLOAD_DIALOG:
                this.updateDownloadDialog(canvas, graph);
        }

        return true;
    }

    private void setSelectedButtonPressed(boolean pressed) {
        this.menuButtons[this.selectedItem * 2].setVisible(!pressed);
        this.menuButtons[this.selectedItem * 2 + 1].setVisible(pressed);
    }

    /**
     * Move with Up and Down and stop at the ends. Select shows the pressed
     * button. Continue without save data opens the no-save window instead of
     * leaving the scene.
     */
    private void updateMenu(GameCanvas canvas) {
        if (canvas.wasKeyPressed(131072)) {
            this.selectedItem--;
            if (this.selectedItem < 0) {
                this.selectedItem = 0;
            } else {
                AudioPlayer.play(1, GameCanvas.commonResources.sound("se_018.mld"), 100, 0);
            }
        }

        if (canvas.wasKeyPressed(524288)) {
            this.selectedItem++;
            if (this.selectedItem > MENU_ITEM_COUNT - 1) {
                this.selectedItem = MENU_ITEM_COUNT - 1;
            } else {
                AudioPlayer.play(1, GameCanvas.commonResources.sound("se_018.mld"), 100, 0);
            }
        }

        if (canvas.wasKeyPressed(1048576)) {
            this.setSelectedButtonPressed(true);
            if (this.selectedItem == MENU_CONTINUE && !this.hasSaveData) {
                this.state = STATE_NO_SAVE_DATA;
            } else {
                this.state = STATE_START_SELECTION;
            }

            AudioPlayer.play(1, GameCanvas.commonResources.sound("se_011.mld"), 100, 0);
        }
    }

    private void showMenu() {
        for (int item = 0; item < MENU_ITEM_COUNT; item++) {
            this.menuButtons[item * 2].setVisible(true);
        }

        this.rightCursor.setVisible(true);
        this.leftCursor.setVisible(true);
        this.state = STATE_WAIT_FOR_FADE_IN;
    }

    /** Act on the selected item after the fade-out completes. */
    private void runSelection(GameCanvas canvas) {
        switch (this.selectedItem) {
            case MENU_NEW_GAME:
                canvas.resetForNewGame();
                canvas.gameState.setCurrentEventId(0);
                canvas.queueScene(EventScene.getInstance());
                AudioPlayer.stop(0);
                break;
            case MENU_CONTINUE:
                canvas.resetForNewGame();
                canvas.saveData.loadSlot(0);
                canvas.gameState.restoreFromSave(canvas);
                canvas.queueScene(RoomScene.getInstance());
                break;
            case MENU_DEDUCTION_MESSAGES:
                canvas.queueScene(MemoListScene.prepare(0));
                break;
            case MENU_OPTIONS:
                canvas.queueScene(OptionsScene.prepare(getInstance()));
                break;
            case MENU_SITE:
                // The site opens in the browser. The title stays active.
                MobileSiteClient.openSite();
                this.state = STATE_WAIT_FOR_FADE_IN;
                this.setSelectedButtonPressed(false);
                canvas.sceneGraph.startFade(1);
                break;
            default:
                break;
        }
    }

    /**
     * Poll the download dialog. No code enters this state in chapter 1.
     *
     * Yes opens a developer page in the browser. The host name suggests a
     * test server. No exits.
     */
    private void updateDownloadDialog(GameCanvas canvas, SceneGraph graph) {
        String choice = canvas.pollSystemDialog(this.dialogNumber);
        if (graph.fadeState != 0) {
            return;
        }

        // "はい" means yes and "いいえ" means no.
        if (choice == null) {
            IApplication.getCurrentApp().terminate();
        } else if (choice.equals("はい")) {
            String[] arguments = new String[]{"http://www.i.t-net-jp.com/~devteam3/oshida/layton/webto/index.html"};

            try {
                IApplication.getCurrentApp().launch(IApplication.LAUNCH_BROWSER, arguments);
            } catch (Exception failure) {
                // The original builds this message and then discards it.
                new StringBuffer().append("URL:").append(arguments[0]).toString();
            }

            canvas.resetInput();
        } else if (choice.equals("いいえ")) {
            IApplication.getCurrentApp().terminate();
        }
    }

    @Override
    public final void leave(GameCanvas canvas) {
        // These are the graph's direct children except the flash rectangle.
        // That rectangle stays attached as in the original. Nested nodes
        // leave with their parents.
        SceneGraph graph = canvas.sceneGraph;
        graph.removeChild(this.rightCursor);
        graph.removeChild(this.leftCursor);
        graph.removeChild(this.noSaveOverlay);
        if (this.art != null) {
            graph.removeChild(this.art.background);
        }

        this.releaseNodes();

        try {
            this.resources.release();
        } catch (Exception ignored) {
            // The original ignores release failures when leaving the scene.
        }

        this.resources = null;
    }

    private void releaseNodes() {
        for (int index = 0; index < this.menuButtons.length; index++) {
            this.menuButtons[index] = null;
        }

        this.rightCursor = null;
        this.leftCursor = null;
        this.noSaveWindow = null;
        this.noSaveText = null;
        this.noSaveIcon = null;
        this.noSaveOverlay = null;
        this.art = null;
    }
}
