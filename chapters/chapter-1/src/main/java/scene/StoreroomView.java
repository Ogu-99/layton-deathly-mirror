package scene;

import c.DrawableNode;
import c.ImageSprite;
import c.MarkupText;
import c.RectangleNode;

/**
 * The storeroom's shared drawable nodes and their button states.
 *
 * StoreroomViewBuilder creates the nodes in draw order. Grid pieces,
 * beam strokes and tray parts belong to their own classes.
 */
final class StoreroomView {
    // Indexes into resetNodes. The reset button and its dialog share them.
    static final int RESET_BUTTON = 0;
    static final int RESET_BUTTON_PRESSED = 1;
    static final int DIALOG_WINDOW = 2;
    static final int DIALOG_QUESTION = 3;
    static final int DIALOG_NOTE = 4;
    static final int YES_BUTTON = 5;
    static final int YES_BUTTON_FOCUSED = 6;
    static final int NO_BUTTON = 7;
    static final int NO_BUTTON_FOCUSED = 8;
    static final int DIALOG_OVERLAY = 9;

    // Yes and no button positions in the dialog overlay, in pixels.
    final int[][] dialogButtonPositions = new int[][]{{41, 103}, {131, 103}};
    // Dialog cursor x for the yes and no buttons.
    final int[] dialogCursorX = new int[]{32, 122};

    final DrawableNode[] resetNodes = new DrawableNode[10];
    // The two tutorial pages and their next-page indicator.
    final ImageSprite[] tutorialNodes = new ImageSprite[3];
    ImageSprite background;
    ImageSprite lamp;
    ImageSprite litLamp;
    ImageSprite boardCursor;
    ImageSprite backCursor;
    ImageSprite trayLeftArrow;
    ImageSprite trayRightArrow;
    ImageSprite dialogCursor;
    ImageSprite resetCursor;
    ImageSprite backButton;
    ImageSprite backButtonPressed;
    ImageSprite hammer;
    ImageSprite heldPart;
    ImageSprite jenniferButton;
    ImageSprite jenniferButtonFocused;
    ImageSprite diaryPanel;
    ImageSprite diaryTitle;
    ImageSprite diaryCursor;
    ImageSprite jenniferCursor;
    ImageSprite diaryBackButton;
    ImageSprite diaryBackButtonPressed;
    MarkupText diaryText;
    // Darkens the room until the light reaches the bulb.
    RectangleNode darknessOverlay;
    RectangleNode trayPanel;
    // An invisible anchor that moves between tray positions.
    RectangleNode trayFrame;
    ImageSprite trayCursor;
    // The builder creates the no-parts message. Nothing ever makes it
    // visible.
    ImageSprite noPartsWindow;
    ImageSprite noPartsIndicator;
    MarkupText noPartsMessage;
    RectangleNode hammerTarget;

    /** Show Jennifer's diary with the given markup text. */
    void showDiary(String text) {
        diaryPanel.setVisible(true);
        jenniferButton.setVisible(false);
        jenniferButtonFocused.setVisible(false);
        jenniferCursor.setVisible(false);
        diaryText.setText(text);
    }

    /** Hide the diary and put its back button at the unpressed position. */
    void hideDiary() {
        diaryPanel.setVisible(false);
        diaryBackButton.setPosition(195, 172);
        diaryBackButtonPressed.setPosition(195, 172);
    }

    /** Show the diary button only after the storeroom is solved. */
    void updateJenniferButton(boolean solved) {
        if (!solved) {
            jenniferButton.setVisible(false);
            jenniferButtonFocused.setVisible(false);
        } else {
            jenniferButton.setVisible(true);
        }
    }

    /** Draw the top-bar back button pressed or released. */
    void setBackButtonPressed(boolean pressed) {
        if (pressed) {
            backButtonPressed.setVisible(true);
            backButtonPressed.setPosition(196, 9);
            backButton.setPosition(196, 9);
        } else {
            backButtonPressed.setVisible(false);
            backButtonPressed.setPosition(194, 7);
            backButton.setPosition(194, 7);
        }
    }

    /** Draw the top-bar reset button pressed or released. */
    void setResetButtonPressed(boolean pressed) {
        if (pressed) {
            resetNodes[RESET_BUTTON_PRESSED].setVisible(true);
            resetNodes[RESET_BUTTON].setPosition(7, 7);
            resetNodes[RESET_BUTTON_PRESSED].setPosition(7, 7);
        } else {
            resetNodes[RESET_BUTTON_PRESSED].setVisible(false);
            resetNodes[RESET_BUTTON].setPosition(5, 5);
            resetNodes[RESET_BUTTON_PRESSED].setPosition(5, 5);
        }
    }

    /** Draw dialog button 0 (yes) or 1 (no) pressed or released. */
    void setDialogButtonPressed(int button, boolean pressed) {
        int nodeOffset = 0;
        if (button == 1) {
            nodeOffset = 2;
        }

        int[] position = dialogButtonPositions[button];
        if (pressed) {
            resetNodes[YES_BUTTON + nodeOffset].setPosition(position[0] + 2, position[1] + 2);
            resetNodes[YES_BUTTON_FOCUSED + nodeOffset].setPosition(position[0] + 2, position[1] + 2);
        } else {
            resetNodes[YES_BUTTON + nodeOffset].setPosition(position[0], position[1]);
            resetNodes[YES_BUTTON_FOCUSED + nodeOffset].setPosition(position[0], position[1]);
        }
    }

    /** Focus dialog button 0 (yes) or 1 (no). */
    void selectDialogButton(int button) {
        dialogCursor.x = dialogCursorX[button];
        if (button == 0) {
            resetNodes[YES_BUTTON_FOCUSED].setVisible(true);
            resetNodes[NO_BUTTON_FOCUSED].setVisible(false);
        } else {
            resetNodes[YES_BUTTON_FOCUSED].setVisible(false);
            resetNodes[NO_BUTTON_FOCUSED].setVisible(true);
        }
    }

    /** Draw the diary button pressed or released and record that state. */
    void setJenniferButtonPressed(boolean pressed, StoreroomCursor cursor) {
        if (pressed) {
            cursor.jenniferButtonPressed = true;
            jenniferButton.setPosition(168, 174);
            jenniferButtonFocused.setPosition(168, 174);
        } else {
            cursor.jenniferButtonPressed = false;
            jenniferButton.setPosition(166, 172);
            jenniferButtonFocused.setPosition(166, 172);
        }
    }

    /**
     * Show or hide the diary button's focus.
     *
     * Showing it also removes the top-bar focus and hides other cursors.
     */
    void showJenniferFocus(boolean focused, StoreroomCursor cursor) {
        if (focused) {
            cursor.topBarFocused = false;
            boardCursor.setVisible(false);
            jenniferButtonFocused.setVisible(true);
            jenniferCursor.setVisible(true);
            backCursor.setVisible(false);
            backButtonPressed.setVisible(false);
            resetCursor.setVisible(false);
            resetNodes[RESET_BUTTON_PRESSED].setVisible(false);
            trayCursor.setVisible(false);
        } else {
            jenniferButtonFocused.setVisible(false);
            jenniferCursor.setVisible(false);
        }
    }

    /**
     * Show the board cursor, or the focused top-bar button.
     *
     * Top-bar selection 0 is reset and any other value is back. The focused
     * button also shows its cursor and its pressed image.
     */
    void showFocus(StoreroomCursor cursor) {
        if (cursor.topBarFocused) {
            boardCursor.setVisible(false);
            if (cursor.topBarSelection == 0) {
                resetCursor.setVisible(true);
                backCursor.setVisible(false);
                resetNodes[RESET_BUTTON_PRESSED].setVisible(true);
                backButtonPressed.setVisible(false);
            } else {
                resetCursor.setVisible(false);
                backCursor.setVisible(true);
                resetNodes[RESET_BUTTON_PRESSED].setVisible(false);
                backButtonPressed.setVisible(true);
            }
        } else {
            boardCursor.setVisible(true);
            resetCursor.setVisible(false);
            resetNodes[RESET_BUTTON_PRESSED].setVisible(false);
            backCursor.setVisible(false);
            backButtonPressed.setVisible(false);
        }
    }

    /**
     * Show or hide the reset button and the back cursor.
     *
     * The diary button changes only when {@code solved} is true.
     */
    void setControlsVisible(boolean visible, boolean solved) {
        resetNodes[RESET_BUTTON].setVisible(visible);
        if (solved) {
            jenniferButton.setVisible(visible);
        }

        backCursor.setVisible(visible);
    }

    /** Detach and drop the reset button and dialog nodes. */
    void releaseResetNodes() {
        for (int index = 0; index < resetNodes.length; index++) {
            if (resetNodes[index] != null) {
                resetNodes[index].detach();
                resetNodes[index] = null;
            }
        }
    }

    /** Detach and drop the tutorial nodes. */
    void releaseTutorial() {
        for (int index = 0; index < 3; index++) {
            if (tutorialNodes[index] != null) {
                tutorialNodes[index].detach();
                tutorialNodes[index] = null;
            }
        }
    }

    /**
     * Detach and drop the named nodes.
     *
     * The order follows the original game's node table. That table lists
     * the beam's source marker between the no-parts message and the hammer
     * target.
     */
    void releaseNamedNodes(StoreroomBeam beam) {
        detach(background);
        background = null;
        detach(lamp);
        lamp = null;
        detach(litLamp);
        litLamp = null;
        detach(boardCursor);
        boardCursor = null;
        detach(backCursor);
        backCursor = null;
        detach(trayLeftArrow);
        trayLeftArrow = null;
        detach(trayRightArrow);
        trayRightArrow = null;
        detach(dialogCursor);
        dialogCursor = null;
        detach(resetCursor);
        resetCursor = null;
        detach(backButton);
        backButton = null;
        detach(backButtonPressed);
        backButtonPressed = null;
        detach(hammer);
        hammer = null;
        detach(heldPart);
        heldPart = null;
        detach(jenniferButton);
        jenniferButton = null;
        detach(jenniferButtonFocused);
        jenniferButtonFocused = null;
        releaseDiaryNodes();
        detach(darknessOverlay);
        darknessOverlay = null;
        releaseTrayNodes();
        beam.releaseSourceMarker();
        detach(hammerTarget);
        hammerTarget = null;
    }

    private void releaseDiaryNodes() {
        detach(diaryPanel);
        diaryPanel = null;
        detach(diaryTitle);
        diaryTitle = null;
        detach(diaryCursor);
        diaryCursor = null;
        detach(jenniferCursor);
        jenniferCursor = null;
        detach(diaryBackButton);
        diaryBackButton = null;
        detach(diaryBackButtonPressed);
        diaryBackButtonPressed = null;
        detach(diaryText);
        diaryText = null;
    }

    private void releaseTrayNodes() {
        detach(trayPanel);
        trayPanel = null;
        detach(trayFrame);
        trayFrame = null;
        detach(trayCursor);
        trayCursor = null;
        detach(noPartsWindow);
        noPartsWindow = null;
        detach(noPartsIndicator);
        noPartsIndicator = null;
        detach(noPartsMessage);
        noPartsMessage = null;
    }

    private static void detach(DrawableNode node) {
        if (node != null) {
            node.detach();
        }
    }
}
