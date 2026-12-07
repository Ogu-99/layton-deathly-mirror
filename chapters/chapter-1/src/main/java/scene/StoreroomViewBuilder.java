package scene;

import c.DrawableNode;
import c.GameCanvas;
import c.ImageSprite;
import c.MarkupText;
import c.RectangleNode;
import c.ResourceArchive;
import c.SceneGraph;
import c.TextLabel;

/**
 * Creates the storeroom's nodes when the scene opens.
 *
 * Children draw in the order they are attached. The steps below follow
 * that order. The part slots and piece sprite arrays are prepared on the
 * way because later nodes depend on them.
 */
final class StoreroomViewBuilder {
    private StoreroomViewBuilder() {
    }

    /** Build every node after the map and the saved state are loaded. */
    static void build(StoreroomScene scene, GameCanvas game, SceneGraph sceneGraph) {
        StoreroomView view = scene.view;
        ResourceArchive resources = scene.resources;
        view.background = ImageSprite.create(resources.image("bg_monooki.jpg"));
        sceneGraph.addChild(view.background);
        buildCursors(view);
        view.darknessOverlay = scene.createDarknessOverlay();
        view.background.addChild(view.darknessOverlay);
        scene.parts.load(game.saveData);
        scene.pieces.allocate(scene.parts.slots);
        view.lamp = ImageSprite.create(resources.image("p_lamp0.gif"));
        view.litLamp = ImageSprite.create(resources.image("p_lamp1.gif"));
        view.litLamp.setVisible(false);
        view.background.addChild(view.lamp);
        view.lamp.addChild(view.litLamp);
        scene.pieces.buildHolesAndFloorboards(view.background, resources, game.saveData);
        scene.beam.build(view.background, resources);
        scene.pieces.buildMirrors(view.background, resources);
        view.hammerTarget = RectangleNode.create(34, 8, 1, 255, 255, 255, 128);
        view.background.addChild(view.hammerTarget);
        view.hammerTarget.setVisible(false);
        scene.pieces.buildWalls(view.background, resources);
        view.heldPart = ImageSprite.create(resources.image("p_kagami.gif"));
        view.heldPart.setVisible(false);
        view.background.addChild(view.heldPart);
        buildTopBar(scene, resources);
        buildResetDialog(view);
        scene.pieces.refresh(game);
        buildTray(scene, resources);
        view.hammer = ImageSprite.create(resources.image("p_hammer.gif"));
        view.background.addChild(view.hammer);
        view.hammer.setVisible(false);
        buildDiary(view, resources, scene.board.diaryText);
        buildNoPartsMessage(view);
        buildTutorial(view, resources, sceneGraph);
    }

    /** Create the arrow cursors. Later steps attach them to their parents. */
    private static void buildCursors(StoreroomView view) {
        view.boardCursor = ImageSprite.create(GameCanvas.commonResources.image("i_cur.gif"));
        view.backCursor = ImageSprite.create(GameCanvas.commonResources.image("i_cur.gif"));
        view.trayLeftArrow = ImageSprite.create(GameCanvas.commonResources.image("i_cur.gif"));
        view.trayRightArrow = ImageSprite.create(GameCanvas.commonResources.image("i_cur.gif"));
        view.dialogCursor = ImageSprite.create(GameCanvas.commonResources.image("i_cur.gif"));
        view.resetCursor = ImageSprite.create(GameCanvas.commonResources.image("i_cur.gif"));
        view.boardCursor.setFlipMode(3);
        view.backCursor.setFlipMode(5);
        view.trayLeftArrow.setFlipMode(4);
        view.trayRightArrow.setFlipMode(5);
        view.dialogCursor.setFlipMode(5);
        view.resetCursor.setFlipMode(4);
        view.trayCursor = ImageSprite.copyImagePlacement(view.boardCursor);
        view.trayCursor.setFlipMode(3);
    }

    /**
     * Create the back, diary and reset buttons.
     *
     * The diary and reset cursors attach here. The back cursor attaches in
     * buildTray.
     */
    private static void buildTopBar(StoreroomScene scene, ResourceArchive resources) {
        StoreroomView view = scene.view;
        view.backButton = ImageSprite.create(GameCanvas.commonResources.image("i_back.gif"));
        view.backButton.setSourceRegion(0, 0, 40, 15);
        view.backButtonPressed = ImageSprite.copyImagePlacement(view.backButton);
        view.backButtonPressed.setSourceRegion(40, 0, 40, 15);
        view.background.addChildAt(view.backButtonPressed, 194, 7);
        view.background.addChildAt(view.backButton, 194, 7);
        view.backButtonPressed.setVisible(false);
        view.jenniferCursor = ImageSprite.copyImagePlacement(view.boardCursor);
        view.background.addChildAt(view.jenniferCursor, 150, 172);
        view.jenniferCursor.setFlipMode(5);
        view.jenniferCursor.setVisible(false);
        view.jenniferButton = ImageSprite.create(resources.image("btn_jennifer.gif"));
        view.jenniferButton.setSourceRegion(0, 0, 71, 15);
        view.jenniferButtonFocused = ImageSprite.copyImagePlacement(view.jenniferButton);
        view.jenniferButtonFocused.setSourceRegion(71, 0, 71, 15);
        view.background.addChildAt(view.jenniferButtonFocused, 166, 172);
        view.background.addChildAt(view.jenniferButton, 166, 172);
        view.jenniferButtonFocused.setVisible(false);
        if (!scene.isSolved()) {
            view.jenniferButton.setVisible(false);
        }

        view.background.addChildAt(view.resetCursor, 60, 6);
        view.resetCursor.setVisible(false);
        view.resetNodes[StoreroomView.RESET_BUTTON] = ImageSprite.create(resources.image("btn_reset.gif"));
        ((ImageSprite)view.resetNodes[StoreroomView.RESET_BUTTON]).setSourceRegion(0, 0, 50, 15);
        view.resetNodes[StoreroomView.RESET_BUTTON_PRESSED] =
            ImageSprite.copyImagePlacement((ImageSprite)view.resetNodes[StoreroomView.RESET_BUTTON]);
        ((ImageSprite)view.resetNodes[StoreroomView.RESET_BUTTON_PRESSED]).setSourceRegion(50, 0, 50, 15);
        view.background.addChildAt(view.resetNodes[StoreroomView.RESET_BUTTON_PRESSED], 5, 5);
        view.background.addChildAt(view.resetNodes[StoreroomView.RESET_BUTTON], 5, 5);
        view.resetNodes[StoreroomView.RESET_BUTTON_PRESSED].setVisible(false);
    }

    /** Create the hidden reset confirmation over a translucent overlay. */
    private static void buildResetDialog(StoreroomView view) {
        DrawableNode[] nodes = view.resetNodes;
        nodes[StoreroomView.DIALOG_WINDOW] = ImageSprite.create(GameCanvas.commonResources.image("win_small1.gif"));
        // Rough English: "Return the room to its starting state?"
        nodes[StoreroomView.DIALOG_QUESTION] = TextLabel.create("へやを最初の状態に戻しますか？");
        // Rough English: "Note: your parts will not be lost."
        nodes[StoreroomView.DIALOG_NOTE] = TextLabel.create("※パーツはなくなりません。");
        ResourceArchive common = GameCanvas.commonResources;
        nodes[StoreroomView.YES_BUTTON] = ImageSprite.create(common.image("yesno_btn0.gif"));
        nodes[StoreroomView.YES_BUTTON_FOCUSED] = ImageSprite.create(common.image("yesno_btn0f.gif"));
        nodes[StoreroomView.NO_BUTTON] = ImageSprite.create(common.image("yesno_btn1.gif"));
        nodes[StoreroomView.NO_BUTTON_FOCUSED] = ImageSprite.create(common.image("yesno_btn1f.gif"));
        nodes[StoreroomView.YES_BUTTON_FOCUSED].setVisible(false);
        DrawableNode overlay = RectangleNode.create(240, 192, 1, 255, 255, 255, 128);
        nodes[StoreroomView.DIALOG_OVERLAY] = overlay;
        view.background.addChild(overlay);
        DrawableNode window = nodes[StoreroomView.DIALOG_WINDOW];
        overlay.addChildAt(
            window,
            (240 - window.getWidth()) / 2,
            (view.background.getHeight() - window.getHeight()) / 2
        );
        int[][] positions = view.dialogButtonPositions;
        overlay.addChildAt(nodes[StoreroomView.YES_BUTTON], positions[0][0], positions[0][1]);
        overlay.addChildAt(nodes[StoreroomView.YES_BUTTON_FOCUSED], positions[0][0], positions[0][1]);
        overlay.addChildAt(nodes[StoreroomView.NO_BUTTON], positions[1][0], positions[1][1]);
        overlay.addChildAt(nodes[StoreroomView.NO_BUTTON_FOCUSED], positions[1][0], positions[1][1]);
        overlay.addChildAt(view.dialogCursor, 122, 110);
        DrawableNode question = nodes[StoreroomView.DIALOG_QUESTION];
        overlay.addChildAt(question, (240 - question.getWidth()) / 2, 72);
        DrawableNode note = nodes[StoreroomView.DIALOG_NOTE];
        overlay.addChildAt(note, (240 - note.getWidth()) / 2, 85);
        view.dialogCursor.x = view.dialogCursorX[1];
        overlay.setVisible(false);
    }

    /**
     * Create the tray panel, its frame, cursors and scroll arrows.
     *
     * This step also attaches the back cursor and the board cursor.
     */
    private static void buildTray(StoreroomScene scene, ResourceArchive resources) {
        StoreroomView view = scene.view;
        view.trayPanel = RectangleNode.create(240, 192, 1, 255, 255, 255, 0);
        view.background.addChild(view.trayPanel);
        scene.tray.buildPartSprites(resources, scene.parts.slots.length);
        view.trayFrame = RectangleNode.create(48, 1, 0, 0, 0, 0, 0);
        view.trayPanel.addChildAt(view.trayFrame, (240 - view.trayFrame.getWidth()) / 2, 195);
        view.background.addChildAt(view.backCursor, 185, 7);
        view.backCursor.setFlipMode(5);
        view.backCursor.setVisible(false);
        view.background.addChildAt(view.boardCursor, scene.cursor.column * 38 + 37, scene.cursor.row * 38 + 20);
        view.trayFrame.addChildAt(view.trayCursor, 15, -2);
        view.trayCursor.setVisible(false);
        view.trayPanel.addChildAt(view.trayLeftArrow, 0, 210);
        view.trayPanel.addChildAt(view.trayRightArrow, 230, 210);
        view.trayLeftArrow.setVisible(false);
        view.trayRightArrow.setVisible(false);
    }

    /** Create the hidden diary panel with its title, text and back button. */
    private static void buildDiary(StoreroomView view, ResourceArchive resources, String diaryText) {
        view.diaryPanel = ImageSprite.create(resources.image("bg_hanyou.jpg"));
        view.background.addChild(view.diaryPanel);
        view.diaryPanel.setVisible(false);
        view.diaryBackButton = ImageSprite.copyImagePlacement(view.backButton);
        view.diaryBackButton.setSourceRegion(0, 0, 40, 15);
        view.diaryBackButtonPressed = ImageSprite.copyImagePlacement(view.backButton);
        view.diaryBackButtonPressed.setSourceRegion(40, 0, 40, 15);
        view.diaryPanel.addChildAt(view.diaryBackButtonPressed, 195, 172);
        view.diaryPanel.addChildAt(view.diaryBackButton, 195, 172);
        view.diaryCursor = ImageSprite.copyImagePlacement(view.boardCursor);
        view.diaryPanel.addChildAt(view.diaryCursor, 186, 173);
        view.diaryCursor.setFlipMode(5);
        view.diaryTitle = ImageSprite.create(resources.image("font_jennifer.gif"));
        view.diaryPanel.addChildAt(view.diaryTitle, 4, 4);
        view.diaryText = MarkupText.create(diaryText);
        view.diaryPanel.addChildAt(view.diaryText, 12, 31);
    }

    /**
     * Create the hidden message window meant for an empty tray. Nothing in
     * chapter 1 makes the window visible.
     */
    private static void buildNoPartsMessage(StoreroomView view) {
        view.noPartsWindow = ImageSprite.copyImagePlacement((ImageSprite)view.resetNodes[StoreroomView.DIALOG_WINDOW]);
        view.noPartsIndicator = ImageSprite.create(GameCanvas.commonResources.image("i_event4.gif"));
        // Rough English: "There are no parts you can use."
        view.noPartsMessage = MarkupText.create("使えるパーツがありません。[end]");
        view.trayPanel.addChild(view.noPartsWindow);
        view.noPartsWindow.addChildAt(view.noPartsIndicator, 190, 65);
        view.noPartsIndicator.startSheetAnimation(
            0,
            0,
            view.noPartsIndicator.getWidth() / 2,
            view.noPartsIndicator.getHeight()
        );
        view.noPartsWindow.addChildAt(view.noPartsMessage, 30, 30);
        view.noPartsWindow.setVisible(false);
    }

    /** Create the two hidden tutorial pages and their next-page indicator. */
    private static void buildTutorial(StoreroomView view, ResourceArchive resources, SceneGraph sceneGraph) {
        ImageSprite[] pages = view.tutorialNodes;
        pages[0] = ImageSprite.create(resources.image("tuto1.gif"));
        pages[1] = ImageSprite.create(resources.image("tuto2.gif"));
        pages[2] = ImageSprite.create(GameCanvas.commonResources.image("i_event4.gif"));
        pages[0].setAlignment(1);
        sceneGraph.addChildAt(pages[0], 120, 0);
        pages[1].setAlignment(1);
        sceneGraph.addChildAt(pages[1], 120, 0);
        sceneGraph.addChildAt(pages[2], 223, 175);
        pages[2].startSheetAnimation(0, 0, pages[2].getWidth() / 2, pages[2].getHeight());
        pages[2].setAnimationTiming(1, 3);
        pages[0].setVisible(false);
        pages[1].setVisible(false);
        pages[2].setVisible(false);
    }
}
