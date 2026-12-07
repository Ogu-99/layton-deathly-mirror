package c;

import com.nttdocomo.ui.Graphics;

/**
 * A message panel with an optional pair of selectable labels.
 *
 * The background is a fixed 426-by-240 pixel fill. It ignores the node
 * position. The reported width and height are zero.
 */
public final class ChoiceDialog extends DrawableNode {
    private MarkupText message;
    private TextLabel separator;
    private TextLabel[] markers;
    private TextLabel[] choices;
    private int selectedChoice;

    /**
     * Create a message with two choices or a message-only dialog.
     *
     * Pass null as firstChoice for a message-only dialog. Otherwise both
     * choice labels must be present. The first choice starts selected.
     * The labels read "first / second" with a red star beside the selected
     * one.
     */
    public static ChoiceDialog create(String text, String firstChoice, String secondChoice) {
        ChoiceDialog dialog = new ChoiceDialog();
        dialog.message = MarkupText.create(text);
        dialog.message.setPosition(36, 17);
        dialog.addChild(dialog.message);
        if (firstChoice != null) {
            dialog.markers = new TextLabel[2];
            dialog.choices = new TextLabel[2];
            // The separator is a full-width slash. The markers are stars.
            dialog.separator = TextLabel.create("／");
            dialog.markers[0] = TextLabel.create("★");
            dialog.choices[0] = TextLabel.create(firstChoice);
            dialog.markers[1] = TextLabel.create("★");
            dialog.choices[1] = TextLabel.create(secondChoice);
            dialog.markers[0].setColor(255, 0, 0);
            dialog.markers[1].setColor(255, 0, 0);
            dialog.separator.setPosition(120, 185);
            dialog.separator.setAlignment(1);
            dialog.markers[0].setAlignment(2);
            dialog.choices[0].addChildAt(dialog.markers[0], -dialog.choices[0].getWidth(), 0);
            dialog.choices[0].setAlignment(2);
            dialog.separator.addChildAt(dialog.choices[0], -dialog.separator.getWidth(), 0);
            dialog.separator.addChildAt(dialog.markers[1], dialog.separator.getWidth(), 0);
            int rightChoiceX = dialog.separator.getWidth() + dialog.markers[1].getWidth();
            dialog.separator.addChildAt(dialog.choices[1], rightChoiceX, 0);
            dialog.addChild(dialog.separator);
            dialog.selectedChoice = 1;
            dialog.selectChoice(0);
        }

        return dialog;
    }

    private void selectChoice(int index) {
        if (this.markers != null) {
            this.markers[this.selectedChoice].setVisible(false);
            this.choices[this.selectedChoice].setColor(0, 0, 0);
            this.selectedChoice = index;
            this.markers[this.selectedChoice].setVisible(true);
            this.choices[this.selectedChoice].setColor(255, 0, 0);
        }
    }

    /**
     * Check the left, right and select keys in that priority order.
     *
     * Left selects the first choice and right selects the second. Return the
     * selected label text when select was pressed. Return null when select
     * was pressed and there are no choices. Return an empty string for any
     * other input.
     */
    public final String pollChoice(GameCanvas canvas) {
        // DoJa key masks: 65536 is Left, 262144 is Right and 1048576 is Select.
        if (canvas.wasKeyPressed(65536)) {
            this.selectChoice(0);
        } else if (canvas.wasKeyPressed(262144)) {
            this.selectChoice(1);
        } else if (canvas.wasKeyPressed(1048576)) {
            if (this.markers == null) {
                return null;
            }

            return this.choices[this.selectedChoice].getText();
        }

        return "";
    }

    /**
     * Drop the choice references. The dialog then acts as message-only.
     *
     * The label nodes stay attached and keep drawing.
     */
    public final void releaseChoices() {
        this.markers = null;
        this.choices = null;
    }

    @Override
    protected final void draw(Graphics graphics, int parentX, int parentY) {
        graphics.setColor(Graphics.getColorOfRGB(250, 230, 130));
        graphics.fillRect(0, 0, 426, 240);
    }

    @Override
    public final int getWidth() {
        return 0;
    }

    @Override
    public final int getHeight() {
        return 0;
    }

    /**
     * Advance the fade by changing visibility instead of alpha.
     *
     * A fade-out hides the dialog on its first update. A fade-in shows it
     * one update after the frame count is reached.
     */
    @Override
    protected final void updateFade(Graphics graphics) {
        if (super.fadeState != 0) {
            if (super.fadeState == 1) {
                super.visible = false;
                super.fadeState = 2;
                return;
            }

            if (super.fadeState == 2) {
                super.fadeState = 0;
                return;
            }

            if (super.fadeState == 3) {
                if (++super.fadeFrame == super.fadeFrames) {
                    super.fadeState = 4;
                    return;
                }
            } else if (super.fadeState == 4) {
                super.visible = true;
                super.fadeState = 0;
            }
        }
    }
}
