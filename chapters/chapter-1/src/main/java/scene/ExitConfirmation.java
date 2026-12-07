package scene;

import c.GameCanvas;
import c.ImageSprite;
import c.TextLabel;

/**
 * The options screen's Exit App window with Yes and No buttons.
 *
 * Each button has a focused image drawn over the normal one. The cursor
 * sits beside the focused button.
 */
final class ExitConfirmation {
    static final int CHOICE_YES = 0;
    static final int CHOICE_NO = 1;

    final ImageSprite window;
    private final ImageSprite yesButton;
    private final ImageSprite yesButtonFocused;
    private final ImageSprite noButton;
    private final ImageSprite noButtonFocused;
    private final ImageSprite cursor;
    private int choice;

    /** Build the hidden window with No focused. The window owns the cursor. */
    ExitConfirmation(ImageSprite cursor) {
        this.cursor = cursor;
        // Rough English: "Exit the app?"
        TextLabel prompt = TextLabel.create("アプリを終了しますか？");
        this.window = ImageSprite.create(GameCanvas.commonResources.image("win_small1.gif"));
        this.yesButton = ImageSprite.create(GameCanvas.commonResources.image("yesno_btn0.gif"));
        this.yesButtonFocused = ImageSprite.create(GameCanvas.commonResources.image("yesno_btn0f.gif"));
        this.noButton = ImageSprite.create(GameCanvas.commonResources.image("yesno_btn1.gif"));
        this.noButtonFocused = ImageSprite.create(GameCanvas.commonResources.image("yesno_btn1f.gif"));
        this.window.addChildAt(prompt, (this.window.getWidth() - prompt.getWidth()) / 2, 24);
        this.window.addChildAt(this.yesButton, 20, 45);
        this.window.addChildAt(this.yesButtonFocused, 20, 45);
        this.window.addChildAt(this.noButton, 115, 45);
        this.window.addChildAt(this.noButtonFocused, 115, 45);
        this.window.addChildAt(this.cursor, 103, 51);
        this.yesButtonFocused.setVisible(false);
        this.noButtonFocused.setVisible(true);
        this.window.setVisible(false);
    }

    /** Return {@link #CHOICE_YES} or {@link #CHOICE_NO}. */
    int choice() {
        return this.choice;
    }

    /** Show the window with No focused. */
    void open() {
        this.window.setVisible(true);
        this.focus(CHOICE_NO);
    }

    void close() {
        this.window.setVisible(false);
    }

    private void focus(int newChoice) {
        this.choice = newChoice;
        if (newChoice == CHOICE_YES) {
            this.cursor.setPosition(8, 51);
            this.yesButtonFocused.setVisible(true);
            this.noButtonFocused.setVisible(false);
        } else {
            this.cursor.setPosition(103, 51);
            this.yesButtonFocused.setVisible(false);
            this.noButtonFocused.setVisible(true);
        }
    }

    /**
     * Move the focus with Left and Right. Return true when Select confirms.
     *
     * A confirmed button moves two pixels down and right.
     */
    boolean update(GameCanvas canvas) {
        if (canvas.wasKeyPressed(65536)) {
            if (this.choice == CHOICE_NO) {
                OptionsScene.playCursorSound();
            }

            this.focus(CHOICE_YES);
        } else if (canvas.wasKeyPressed(262144)) {
            if (this.choice == CHOICE_YES) {
                OptionsScene.playCursorSound();
            }

            this.focus(CHOICE_NO);
        } else if (canvas.wasKeyPressed(1048576)) {
            this.shiftChosenButton(2);
            return true;
        }

        return false;
    }

    /** Move the chosen button pair by an offset on both axes. */
    void shiftChosenButton(int offset) {
        if (this.choice == CHOICE_YES) {
            OptionsPanel.shift(this.yesButton, offset);
            OptionsPanel.shift(this.yesButtonFocused, offset);
        } else {
            OptionsPanel.shift(this.noButton, offset);
            OptionsPanel.shift(this.noButtonFocused, offset);
        }
    }

    /** Return the confirmation sound: se_011 for Yes and se_004 for No. */
    String confirmationSound() {
        return this.choice == CHOICE_YES ? "se_011.mld" : "se_004.mld";
    }
}
