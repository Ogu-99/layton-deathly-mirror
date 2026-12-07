package scene;

import c.AudioPlayer;
import c.GameCanvas;
import c.GameStrings;
import c.ImageSprite;
import c.ResourceArchive;
import c.SceneGraph;
import c.TextLabel;

/**
 * Centered message window for the InfoWindow command.
 *
 * The window kind selects the message. Kind 0 announces a memo update.
 * Kind 7 asks to save. Kind 9 says that all memos are solved. Kind 12
 * announces an item. Kinds 1 to 6 and 10 load an icon archive but show no
 * text and keep the cursor image as their icon. The detail value selects
 * the icon or item.
 *
 * The scene creates the nodes on entry and releases them on exit. The
 * object itself lives as long as the scene. {@link EventInfoInput} handles
 * the keys while the window is open.
 */
final class EventInfoWindow {
    static final int KIND_MEMO_UPDATED = 0;
    static final int KIND_SAVE_PROMPT = 7;
    static final int KIND_ALL_MEMOS_SOLVED = 9;
    static final int KIND_MEMO_ICON = 10;
    static final int KIND_ITEM = 12;

    ImageSprite panel;
    ImageSprite[] yesNoButtons;
    ImageSprite yesNoCursor;
    private TextLabel message;
    private final TextLabel[] lines = new TextLabel[2];
    private ImageSprite icon;
    private ImageSprite nextIcon;
    private ResourceArchive iconResources;
    int kind = 0;
    int detail = 0;

    /**
     * Set when the first kind-10 window should start event 100 instead.
     * EventCommands clears it after the redirect.
     */
    boolean memoEventPending = false;

    /** Create the hidden window and add it to the scene graph. */
    void create(SceneGraph graph, ResourceArchive windowResources) {
        this.nextIcon = ImageSprite.create(windowResources.image("i_event4.gif"));
        this.nextIcon.startSheetAnimation(0, 0, 14, 14);
        this.nextIcon.setVisible(false);
        this.panel = ImageSprite.create(windowResources.image("win_small1.gif"));
        graph.addChildAt(this.panel, (240 - this.panel.getWidth()) / 2, (192 - this.panel.getHeight()) / 2);

        // Rough English: "... was added to the puzzle dictionary!" The
        // prepare method clears this text before the window shows.
        this.message = TextLabel.create("がナゾ辞典に追加された！");
        this.lines[0] = TextLabel.create("");
        this.lines[1] = TextLabel.create("");
        this.icon = ImageSprite.create(GameCanvas.commonResources.image("i_cur.gif"));
        this.icon.setVisible(false);
        this.addButtons();
        this.message.setAlignment(1);
        this.lines[0].setAlignment(1);
        this.lines[1].setAlignment(1);
        int centerX = this.panel.getWidth() / 2;
        this.panel.addChildAt(this.lines[0], centerX, 20);
        this.panel.addChildAt(this.lines[1], centerX, 45);
        this.panel.addChildAt(this.message, centerX, 70);
        this.panel.addChildAt(this.icon, (this.panel.getWidth() - this.icon.getWidth()) / 2, 20);
        int iconX = this.panel.getWidth() - this.nextIcon.getWidth() - 3;
        int iconY = this.panel.getHeight() - this.nextIcon.getHeight() - 3;
        this.panel.addChildAt(this.nextIcon, iconX, iconY);
        this.panel.setVisible(false);
        this.panel.startTimedFadeWithChildren(0, 1);
    }

    private void addButtons() {
        this.yesNoButtons = new ImageSprite[2];
        this.yesNoButtons[0] = ImageSprite.create(GameCanvas.commonResources.image("yesno_btn0f.gif"));
        this.yesNoButtons[1] = ImageSprite.create(GameCanvas.commonResources.image("yesno_btn1.gif"));
        this.panel.addChildAt(this.yesNoButtons[0], 20, 60);
        this.panel.addChildAt(this.yesNoButtons[1], 140, 60);
        this.yesNoButtons[0].setVisible(false);
        this.yesNoButtons[1].setVisible(false);
        this.yesNoCursor = ImageSprite.create(GameCanvas.commonResources.image("i_cur.gif"));
        this.yesNoCursor.setFlipMode(5);
        this.panel.addChildAt(this.yesNoCursor, 7, 66);
        this.yesNoCursor.setVisible(false);
    }

    /**
     * Prepare the window for the current kind and detail.
     *
     * The first kind-10 window sets story flag 0 and only marks
     * {@link #memoEventPending}. A failed icon load leaves the window as it
     * was. A kind-12 window also records the item in the save data.
     */
    void prepare(GameCanvas game) {
        if (this.kind == KIND_MEMO_ICON && !game.gameState.hasStoryFlag(0)) {
            game.gameState.setStoryFlag(0);
            this.memoEventPending = true;
            return;
        }

        String[] iconNames = new String[1];
        String itemName = "";
        if (usesIcon(this.kind)) {
            this.iconResources = new ResourceArchive();
            if (this.kind == KIND_ITEM) {
                itemName = this.chooseItem(iconNames, game);
            } else {
                iconNames[0] = this.iconName();
            }

            if (!this.iconResources.load(iconNames)) {
                return;
            }
        }

        this.lines[0].setText("");
        this.lines[1].setText("");
        this.message.setText("");
        this.layout(itemName, iconNames[0]);
    }

    private static boolean usesIcon(int kind) {
        return kind == 1 || kind == 2 || kind == 3 || kind == 4 || kind == 5 || kind == 6 || kind == 10 || kind == 12;
    }

    /** Return the icon resource for kinds 1 to 6 and 10. */
    private String iconName() {
        switch (this.kind) {
            case 1:
                return "i_dog".concat(GameStrings.zeroPad(this.detail - 1, 2).concat(".gif"));
            case 2:
                return "i_piece.gif";
            case 3:
            case 4:
                return "i_house".concat(GameStrings.zeroPad(this.detail, 2).concat(".gif"));
            case 5:
                return "i_fish.gif";
            case 6:
                return "i_clock.gif";
            default:
                return "icon_memotuika.gif";
        }
    }

    /**
     * Choose the kind-12 item and mark it in the save data.
     *
     * Details 0 to 3 are mirror shards stored as items 1 to 4. Details 4 and
     * 5 are the floorboard and hammer stored as items 5 and 6. Other details
     * leave the icon name null and store item 0.
     */
    private String chooseItem(String[] iconNames, GameCanvas game) {
        String itemName = "";
        int itemNumber = 0;
        if (this.detail < 4) {
            iconNames[0] = "p_kagami.gif";
            // Rough English: "mirror shard".
            itemName = "鏡のかけら";
            itemNumber = 1 + this.detail;
        } else if (this.detail == 4) {
            iconNames[0] = "p_yuka.gif";
            // Rough English: "floorboard".
            itemName = "床板";
            itemNumber = 5;
        } else if (this.detail == 5) {
            iconNames[0] = "p_hammer.gif";
            // Rough English: "hammer".
            itemName = "ハンマー";
            itemNumber = 6;
        }

        game.saveData.getStoreroom().addPart(itemNumber);
        return itemName;
    }

    private void layout(String itemName, String iconName) {
        boolean showIcon = true;
        boolean showButtons = false;
        boolean showNextIcon = true;
        int centerX = this.panel.getWidth() / 2;
        if (this.kind == KIND_MEMO_UPDATED) {
            // Rough English: "The deduction messages have been updated!"
            // "すいりメッセージ" is literally "deduction message". The code
            // calls these entries memos. The title menu uses the same term.
            this.lines[0].setText("すいりメッセージが");
            this.lines[0].setPosition(centerX, 24);
            this.message.setText("更新されました！");
            this.message.setPosition(centerX, 43);
            showIcon = false;
        }

        if (this.kind == KIND_SAVE_PROMPT) {
            // Rough English: "Record your progress so far?" and "Previous
            // data will be overwritten."
            this.lines[0].setText("これまでの経過を記録しますか？");
            this.lines[0].setPosition(centerX, 12);
            this.message.setText("以前のデータは上書きされます。");
            this.message.setPosition(centerX, 12 + GameCanvas.font.getHeight() + 2);
            this.yesNoButtons[0].setImage(GameCanvas.commonResources.image("yesno_btn0.gif"));
            this.yesNoButtons[1].setImage(GameCanvas.commonResources.image("yesno_btn1f.gif"));
            this.yesNoButtons[0].setPosition(25, 44);
            this.yesNoButtons[1].setPosition(115, 44);
            this.yesNoCursor.setPosition(EventInfoInput.CURSOR_NO_X, EventInfoInput.CURSOR_Y);
            showButtons = true;
            showIcon = false;
            showNextIcon = false;
        }

        if (this.kind == KIND_ALL_MEMOS_SOLVED) {
            // Rough English: "All deduction messages have been solved!"
            this.lines[0].setText("すべてのすいりメッセージが");
            this.lines[0].setPosition(centerX, 24);
            this.lines[1].setText("解きあかされました！");
            this.lines[1].setPosition(centerX, 43);
            showIcon = false;
        }

        if (this.kind == KIND_ITEM) {
            // Rough English: "Obtained <item>."
            this.message.setText(itemName.concat("を手に入れました。"));
            this.message.setPosition(centerX, 50);
            this.icon.setImage(this.iconResources.image(iconName));
            this.icon.setPosition((this.panel.getWidth() - this.icon.getWidth()) / 2, 14);
        }

        this.icon.setVisible(showIcon);
        this.yesNoButtons[0].setVisible(showButtons);
        this.yesNoButtons[1].setVisible(showButtons);
        this.yesNoCursor.setVisible(showButtons);
        this.nextIcon.setVisible(showNextIcon);
        this.message.setAlignment(1);
        this.lines[0].setAlignment(1);
        this.lines[1].setAlignment(1);
    }

    /**
     * Fade the window in. Return true once it is shown.
     *
     * Completion plays the opening sound. Kind 11 asks the window archive
     * for {@code se_034.mld}. That archive does not load the file. The
     * kind-11 window therefore passes a null sound to AudioPlayer.
     */
    boolean updateOpening(ResourceArchive windowResources) {
        if (this.panel.fadeState == 0) {
            this.panel.startFadeWithChildren(1);
            this.panel.setVisible(true);
        } else if (this.panel.fadeState == 4) {
            if (this.kind == 11) {
                AudioPlayer.play(2, windowResources.sound("se_034.mld"), 100);
            } else {
                AudioPlayer.play(2, GameCanvas.commonResources.sound("se_011.mld"), 100);
            }

            return true;
        }

        return false;
    }

    /** Fade the window out and drop its icon. Return true once hidden. */
    boolean updateClosing() {
        if (this.panel.fadeState == 0) {
            this.panel.startFadeWithChildren(0);
        } else if (this.panel.fadeState == 2) {
            this.nextIcon.setVisible(false);
            this.icon.setImage(GameCanvas.commonResources.image("i_cur.gif"));
            this.releaseIconResources();
            return true;
        }

        return false;
    }

    void releaseIconResources() {
        if (this.iconResources != null) {
            this.iconResources.release();
            this.iconResources = null;
        }
    }

    /** Detach the window nodes. The icon archive is released separately. */
    void release(SceneGraph graph) {
        this.panel.removeChild(this.nextIcon);
        this.nextIcon = null;
        this.panel.removeChild(this.message);
        this.message = null;
        for (int line = 0; line < this.lines.length; line++) {
            this.panel.removeChild(this.lines[line]);
            this.lines[line] = null;
        }

        this.panel.removeChild(this.icon);
        this.icon = null;
        this.panel.removeChild(this.yesNoCursor);
        this.yesNoCursor = null;
        if (this.yesNoButtons != null) {
            for (int button = 0; button < this.yesNoButtons.length; button++) {
                this.panel.removeChild(this.yesNoButtons[button]);
                this.yesNoButtons[button] = null;
            }
        }

        graph.removeChild(this.panel);
        this.panel = null;
    }
}
