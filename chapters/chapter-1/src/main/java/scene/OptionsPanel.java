package scene;

import c.GameCanvas;
import c.ImageSprite;
import c.RectangleNode;
import c.ResourceArchive;
import c.SceneGraph;

/**
 * The options screen's sprites, layout and selection display.
 *
 * The panel is centered on x 120. Its children use x positions relative
 * to that center. Rows are sound, vibration and the bottom buttons.
 */
final class OptionsPanel {
    static final int ROW_SOUND = 0;
    static final int ROW_VIBRATION = 1;
    static final int ROW_BUTTONS = 2;
    // Columns of the bottom row.
    static final int COLUMN_EXIT = 0;
    static final int COLUMN_BACK = 1;

    // Panel-relative cursor y and right-cursor x for each row.
    private static final int[] ROW_CURSOR_Y = new int[]{68, 108, 167};
    private static final int[] ROW_RIGHT_CURSOR_X = new int[]{173, 173, 179};

    final ExitConfirmation exitDialog;
    private final ImageSprite panel;
    private final ImageSprite header;
    private final ImageSprite volumeLoud;
    private final ImageSprite volumeMedium;
    private final ImageSprite volumeSoft;
    private final ImageSprite vibrationOn;
    private final ImageSprite volumeOff;
    private final ImageSprite vibrationOff;
    private final ImageSprite backButton;
    private final ImageSprite backButtonHighlighted;
    private final ImageSprite leftCursor;
    private final ImageSprite rightCursor;
    private final ImageSprite exitButton;
    private final ImageSprite exitButtonHighlighted;
    private RectangleNode dimOverlay;

    /**
     * Create the sprites from the scene's loaded resource batch.
     *
     * The button images hold normal and highlighted halves side by side.
     */
    OptionsPanel(ResourceArchive resources, String[] names) {
        // Images read 大 loud, 中 medium, 小 soft, オン on and オフ off.
        // Entries 6 and 7 are both i_option4.gif, the shared off image.
        this.panel = ImageSprite.create(resources.image(names[0]));
        this.header = ImageSprite.create(resources.image(names[1]));
        this.volumeLoud = ImageSprite.create(resources.image(names[2]));
        this.volumeMedium = ImageSprite.create(resources.image(names[3]));
        this.volumeSoft = ImageSprite.create(resources.image(names[4]));
        this.vibrationOn = ImageSprite.create(resources.image(names[5]));
        this.volumeOff = ImageSprite.create(resources.image(names[6]));
        this.vibrationOff = ImageSprite.create(resources.image(names[7]));

        // "2.もどる" means 2: Back. "1.アプリ終了" means 1: Exit App.
        this.backButton = ImageSprite.create(GameCanvas.commonResources.image("i_back.gif"));
        this.backButton.setSourceRegion(0, 0, 40, 15);
        this.backButtonHighlighted = ImageSprite.copyImagePlacement(this.backButton);
        this.backButtonHighlighted.setSourceRegion(40, 0, 40, 15);
        this.exitButton = ImageSprite.create(resources.image("i_end.gif"));
        this.exitButton.setSourceRegion(0, 0, 55, 15);
        this.exitButtonHighlighted = ImageSprite.copyImagePlacement(this.exitButton);
        this.exitButtonHighlighted.setSourceRegion(55, 0, 55, 15);
        this.leftCursor = ImageSprite.create(GameCanvas.commonResources.image("i_cur.gif"));
        this.leftCursor.setFlipMode(4);
        this.rightCursor = ImageSprite.copyImagePlacement(this.leftCursor);
        this.rightCursor.setFlipMode(5);
        ImageSprite dialogCursor = ImageSprite.copyImagePlacement(this.leftCursor);
        dialogCursor.setFlipMode(5);
        this.exitDialog = new ExitConfirmation(dialogCursor);
    }

    /**
     * Add the panel to the graph and lay out the panel's children. The
     * panel is the only node that this class adds to the graph directly.
     */
    void attach(SceneGraph graph) {
        this.panel.setAlignment(1);
        graph.addChildAt(this.panel, 120, 0);
        int halfWidth = this.panel.getWidth() / 2;
        this.panel.addChildAt(this.header, (240 - this.header.getWidth() - this.panel.getWidth()) / 2, 0);
        this.panel.addChildAt(this.volumeLoud, 154 - halfWidth, 67);
        this.panel.addChildAt(this.volumeMedium, 154 - halfWidth, 67);
        this.panel.addChildAt(this.volumeSoft, 154 - halfWidth, 67);
        this.panel.addChildAt(this.volumeOff, 154 - halfWidth, 67);
        this.panel.addChildAt(this.vibrationOn, 154 - halfWidth, 107);
        this.panel.addChildAt(this.vibrationOff, 154 - halfWidth, 107);
        this.panel.addChildAt(this.backButtonHighlighted, 190 - halfWidth, 167);
        this.panel.addChildAt(this.backButton, 190 - halfWidth, 167);
        this.panel.addChildAt(this.exitButtonHighlighted, 10 - halfWidth, 167);
        this.panel.addChildAt(this.exitButton, 10 - halfWidth, 167);
        this.panel.addChild(this.leftCursor);
        this.panel.addChild(this.rightCursor);
        this.dimOverlay = RectangleNode.create(this.panel.getWidth(), 240, 1, 255, 255, 255, 200);
        this.panel.addChildAt(this.dimOverlay, -this.panel.getWidth() / 2, 0);
        this.dimOverlay.setVisible(false);
        int windowX = (this.dimOverlay.getWidth() - this.exitDialog.window.getWidth()) / 2;
        this.dimOverlay.addChildAt(this.exitDialog.window, windowX, 70);
    }

    void detach(SceneGraph graph) {
        graph.removeChild(this.panel);
    }

    /** Show the image for volume level 0 to 3. Other levels hide all four. */
    void showVolume(int level) {
        this.volumeLoud.setVisible(false);
        this.volumeMedium.setVisible(false);
        this.volumeSoft.setVisible(false);
        this.volumeOff.setVisible(false);
        switch (level) {
            case 0:
                this.volumeOff.setVisible(true);
                return;
            case 1:
                this.volumeSoft.setVisible(true);
                return;
            case 2:
                this.volumeMedium.setVisible(true);
                return;
            case 3:
                this.volumeLoud.setVisible(true);
        }
    }

    void showVibration(boolean enabled) {
        this.vibrationOn.setVisible(enabled);
        this.vibrationOff.setVisible(!enabled);
    }

    /**
     * Place the row cursors and highlight the selected bottom button.
     *
     * Exit App shows only the left cursor. Back shows only the right cursor.
     * The sound and vibration rows show the left cursor and move both
     * cursors. They leave the right cursor's visibility as it was.
     */
    void showSelection(int row, int column) {
        int halfWidth = this.panel.getWidth() / 2;
        int cursorY = ROW_CURSOR_Y[row];
        int rightX = ROW_RIGHT_CURSOR_X[row] - halfWidth;
        if (row != ROW_BUTTONS) {
            this.backButtonHighlighted.setVisible(false);
            this.leftCursor.setVisible(true);
            this.exitButtonHighlighted.setVisible(false);
            this.leftCursor.setPosition(rightX - 30, cursorY);
            this.rightCursor.setPosition(rightX, cursorY);
            return;
        }

        if (column == COLUMN_EXIT) {
            this.exitButtonHighlighted.setVisible(true);
            this.backButtonHighlighted.setVisible(false);
            this.leftCursor.setVisible(true);
            this.leftCursor.setPosition(68 - halfWidth, cursorY);
            this.rightCursor.setVisible(false);
        } else {
            this.backButtonHighlighted.setVisible(true);
            this.exitButtonHighlighted.setVisible(false);
            this.leftCursor.setVisible(false);
            this.leftCursor.setPosition(rightX - 30, cursorY);
            this.rightCursor.setVisible(true);
            this.rightCursor.setPosition(rightX, cursorY);
        }
    }

    /** Show Back as pressed, two pixels down and right. */
    void pressBack() {
        shift(this.backButton, 2);
        shift(this.backButtonHighlighted, 2);
    }

    /** Show Exit App as pressed and open the dialog with No focused. */
    void openExitDialog() {
        this.dimOverlay.setVisible(true);
        this.exitDialog.open();
        shift(this.exitButton, 2);
        shift(this.exitButtonHighlighted, 2);
    }

    /** Release the pressed Exit App and No buttons and hide the dialog. */
    void closeExitDialog() {
        shift(this.exitButton, -2);
        shift(this.exitButtonHighlighted, -2);
        this.exitDialog.shiftChosenButton(-2);
        this.dimOverlay.setVisible(false);
        this.exitDialog.close();
    }

    /** Move a sprite by the same offset on both axes. */
    static void shift(ImageSprite sprite, int offset) {
        sprite.setPosition(sprite.x + offset, sprite.y + offset);
    }
}
