package scene;

import c.AudioPlayer;
import c.DrawableNode;
import c.GameCanvas;
import c.ImageSprite;
import c.RectangleNode;
import c.TextLabel;
import com.nttdocomo.ui.Display;

/**
 * The bag menu's yes/no question about returning to the title screen.
 *
 * A translucent white overlay covers the bag and holds a small window with
 * the question. A chosen button stays pressed for more than 300
 * milliseconds before {@link #update} reports the answer. The dialog starts
 * hidden with "no" selected. The selection persists while the bag stays open.
 */
final class TitleReturnDialog {
    static final int PENDING = 0;
    static final int ANSWERED_YES = 1;
    static final int ANSWERED_NO = 2;

    private static final int CHOICE_YES = 0;
    private static final int CHOICE_NO = 1;

    /** Overlay pixel positions of the yes and no buttons. */
    private static final int[][] BUTTON_POSITIONS = new int[][]{{41, 97}, {131, 97}};
    /** Overlay pixel positions of the cursor for the yes and no buttons. */
    private static final int[][] CURSOR_POSITIONS = new int[][]{{32, 104}, {122, 104}};

    private final DrawableNode overlay;
    private DrawableNode window;
    private DrawableNode yesButton;
    private DrawableNode yesFocus;
    private DrawableNode noButton;
    private DrawableNode noFocus;
    private DrawableNode cursor;
    private DrawableNode questionText;
    private DrawableNode noteText;
    private int selectedChoice = CHOICE_NO;
    /** Time since a button was pressed. Zero while no button is pressed. */
    private int pressDelayMillis = 0;

    private TitleReturnDialog(DrawableNode overlay) {
        this.overlay = overlay;
    }

    /**
     * Build the hidden dialog as the last child of the bag.
     *
     * @param cursorTemplate the bag's cursor sprite. The dialog's cursor
     *     shares its image.
     */
    static TitleReturnDialog create(DrawableNode bag, ImageSprite cursorTemplate) {
        DrawableNode overlay = RectangleNode.create(bag.getWidth(), bag.getHeight(), 1, 255, 255, 255, 128);
        bag.addChild(overlay);
        overlay.setVisible(false);
        TitleReturnDialog dialog = new TitleReturnDialog(overlay);
        dialog.buildWindow();
        dialog.buildButtons(cursorTemplate);
        dialog.buildTexts();

        return dialog;
    }

    private void buildWindow() {
        window = ImageSprite.create(GameCanvas.commonResources.image("win_small1.gif"));
        overlay.addChildAt(window, (240 - window.getWidth()) / 2, 50);
    }

    private void buildButtons(ImageSprite cursorTemplate) {
        yesButton = ImageSprite.create(GameCanvas.commonResources.image("yesno_btn0.gif"));
        yesFocus = ImageSprite.create(GameCanvas.commonResources.image("yesno_btn0f.gif"));
        overlay.addChildAt(yesButton, BUTTON_POSITIONS[CHOICE_YES][0], BUTTON_POSITIONS[CHOICE_YES][1]);
        overlay.addChildAt(yesFocus, BUTTON_POSITIONS[CHOICE_YES][0], BUTTON_POSITIONS[CHOICE_YES][1]);
        yesFocus.setVisible(false);
        noButton = ImageSprite.create(GameCanvas.commonResources.image("yesno_btn1.gif"));
        noFocus = ImageSprite.create(GameCanvas.commonResources.image("yesno_btn1f.gif"));
        overlay.addChildAt(noButton, BUTTON_POSITIONS[CHOICE_NO][0], BUTTON_POSITIONS[CHOICE_NO][1]);
        overlay.addChildAt(noFocus, BUTTON_POSITIONS[CHOICE_NO][0], BUTTON_POSITIONS[CHOICE_NO][1]);

        ImageSprite cursorSprite = ImageSprite.copyImagePlacement(cursorTemplate);
        cursor = cursorSprite;
        overlay.addChildAt(cursor, 122, 104);
        cursorSprite.setFlipMode(5);
    }

    private void buildTexts() {
        // Rough English: "Return to the title screen?"
        TextLabel question = TextLabel.create("タイトル画面へ戻りますか？");
        // Rough English: "Note: the current data will not be saved."
        TextLabel note = TextLabel.create("※現在のデータはセーブされません。", 0);
        overlay.addChildAt(question, overlay.getWidth() / 2, 62);
        overlay.addChildAt(note, overlay.getWidth() / 2, 74);
        question.setAlignment(1);
        note.setAlignment(1);
        questionText = question;
        noteText = note;
    }

    void show() {
        overlay.setVisible(true);
    }

    /**
     * Handle one frame of input while the dialog is shown.
     *
     * Moving and pressing are ignored while a pressed button is waiting.
     * A "no" answer hides the dialog. A "yes" answer leaves it shown.
     *
     * @return {@link #PENDING}, {@link #ANSWERED_YES} or {@link #ANSWERED_NO}
     */
    int update(GameCanvas canvas) {
        if (canvas.wasKeyPressed(1 << Display.KEY_LEFT) && pressDelayMillis == 0) {
            selectedChoice--;
            if (selectedChoice < CHOICE_YES) {
                selectedChoice = CHOICE_YES;
            } else {
                AudioPlayer.play(1, GameCanvas.commonResources.sound("se_018.mld"), 100, 0);
            }
        }

        if (canvas.wasKeyPressed(1 << Display.KEY_RIGHT) && pressDelayMillis == 0) {
            selectedChoice++;
            if (selectedChoice > CHOICE_NO) {
                selectedChoice = CHOICE_NO;
            } else {
                AudioPlayer.play(1, GameCanvas.commonResources.sound("se_018.mld"), 100, 0);
            }
        }

        if (canvas.wasKeyPressed(1 << Display.KEY_SELECT) && pressDelayMillis == 0) {
            pressSelectedButton();
        }

        showChoice();
        return advancePressDelay(canvas);
    }

    /** Shift the selected button two pixels to show it pressed. */
    private void pressSelectedButton() {
        if (selectedChoice == CHOICE_YES) {
            int x = BUTTON_POSITIONS[CHOICE_YES][0] + 2;
            int y = BUTTON_POSITIONS[CHOICE_YES][1] + 2;
            yesButton.setPosition(x, y);
            yesFocus.setPosition(x, y);
            AudioPlayer.play(1, GameCanvas.commonResources.sound("se_011.mld"), 100, 0);
        } else {
            int x = BUTTON_POSITIONS[CHOICE_NO][0] + 2;
            int y = BUTTON_POSITIONS[CHOICE_NO][1] + 2;
            noButton.setPosition(x, y);
            noFocus.setPosition(x, y);
            AudioPlayer.play(1, GameCanvas.commonResources.sound("se_004.mld"), 100, 0);
        }
    }

    private void showChoice() {
        cursor.setPosition(CURSOR_POSITIONS[selectedChoice][0], CURSOR_POSITIONS[selectedChoice][1]);
        yesFocus.setVisible(false);
        noFocus.setVisible(false);
        if (selectedChoice == CHOICE_YES) {
            yesFocus.setVisible(true);
        } else {
            noFocus.setVisible(true);
        }
    }

    private int advancePressDelay(GameCanvas canvas) {
        // The x position shows which button is pressed. A pressed "no"
        // takes precedence.
        int pressed = PENDING;
        if (yesButton.x == BUTTON_POSITIONS[CHOICE_YES][0] + 2) {
            pressed = ANSWERED_YES;
        }

        if (noButton.x == BUTTON_POSITIONS[CHOICE_NO][0] + 2) {
            pressed = ANSWERED_NO;
        }

        if (pressed == PENDING) {
            return PENDING;
        }

        pressDelayMillis += canvas.getFrameDurationMillis();
        if (pressDelayMillis <= 300) {
            return PENDING;
        }

        // Only the "no" button is released. The bag leaves after "yes".
        pressDelayMillis = 0;
        noButton.setPosition(BUTTON_POSITIONS[CHOICE_NO][0], BUTTON_POSITIONS[CHOICE_NO][1]);
        noFocus.setPosition(BUTTON_POSITIONS[CHOICE_NO][0], BUTTON_POSITIONS[CHOICE_NO][1]);
        if (pressed == ANSWERED_NO) {
            overlay.setVisible(false);
        }

        return pressed;
    }

    /** Detach every dialog node. The images belong to the common resources. */
    void release() {
        DrawableNode[] nodes = new DrawableNode[]{
            noteText,
            questionText,
            cursor,
            noFocus,
            noButton,
            yesFocus,
            yesButton,
            window,
            overlay
        };
        for (DrawableNode node : nodes) {
            if (node != null) {
                node.detach();
            }
        }
    }
}
