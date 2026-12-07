package scene;

import c.AudioPlayer;
import c.GameCanvas;
import c.SceneGraph;

/**
 * Key handling while an InfoWindow is fully shown.
 *
 * Most kinds close on the confirm key. The memo-update window can chain
 * into the all-memos-solved window. The save prompt opens the save scene
 * after "yes" and closes after "no".
 */
final class EventInfoInput {
    /** Keep the window open. */
    static final int STAY = 0;

    /** Fade the window out and continue the script. */
    static final int CLOSE = 1;

    /** The window was prepared again and must fade in. */
    static final int REOPEN = 2;

    static final int CURSOR_YES_X = 15;
    static final int CURSOR_NO_X = 105;
    static final int CURSOR_Y = 50;

    private static final int LEFT_KEY = 1 << 16;
    private static final int RIGHT_KEY = 1 << 18;
    private static final int CONFIRM_KEY = 1 << 20;

    private EventInfoInput() {
    }

    /**
     * Handle one update. Return {@link #STAY}, {@link #CLOSE} or
     * {@link #REOPEN}.
     */
    static int update(EventInfoWindow window, GameCanvas game, SceneGraph graph) {
        if (window.kind == EventInfoWindow.KIND_SAVE_PROMPT) {
            return updateSavePrompt(window, game, graph);
        }

        if (window.kind == EventInfoWindow.KIND_MEMO_UPDATED) {
            return updateMemoUpdated(window, game);
        }

        if (game.wasKeyPressed(CONFIRM_KEY)) {
            return CLOSE;
        }

        return STAY;
    }

    /**
     * Confirm closes the window unless every memo is solved. In that case
     * the window fades out and returns as the all-memos-solved window.
     */
    private static int updateMemoUpdated(EventInfoWindow window, GameCanvas game) {
        int result = STAY;
        if (window.panel.fadeState == 0 && game.wasKeyPressed(CONFIRM_KEY)) {
            if (game.saveData.areAllMemosSolved()) {
                window.panel.startFadeWithChildren(0);
            } else {
                result = CLOSE;
            }
        }

        if (window.panel.fadeState == 2) {
            window.kind = EventInfoWindow.KIND_ALL_MEMOS_SOLVED;
            window.prepare(game);
            result = REOPEN;
        }

        return result;
    }

    /**
     * Move between "yes" and "no" or confirm the choice.
     *
     * The window opens with the cursor on "no".
     *
     * "Yes" fades the screen out. The save scene is then queued on every
     * update after the fade completes. Each pressed button shifts two
     * pixels down and right.
     */
    private static int updateSavePrompt(EventInfoWindow window, GameCanvas game, SceneGraph graph) {
        int result = STAY;
        if (graph.fadeState == 0) {
            if (game.wasKeyPressed(CONFIRM_KEY)) {
                result = confirmSavePrompt(window, graph);
            } else if (game.wasKeyPressed(LEFT_KEY)) {
                selectSaveButton(window, CURSOR_YES_X, "yesno_btn0f.gif", "yesno_btn1.gif");
            } else if (game.wasKeyPressed(RIGHT_KEY)) {
                selectSaveButton(window, CURSOR_NO_X, "yesno_btn0.gif", "yesno_btn1f.gif");
            }
        }

        if (graph.fadeState == 2) {
            game.queueScene(SaveScene.prepare(2));
        }

        return result;
    }

    private static int confirmSavePrompt(EventInfoWindow window, SceneGraph graph) {
        if (window.yesNoCursor.x == CURSOR_YES_X) {
            AudioPlayer.play(1, GameCanvas.commonResources.sound("se_011.mld"), 100, 0);
            graph.startFade(0);
            pressButton(window, 0);
            return STAY;
        }

        AudioPlayer.play(1, GameCanvas.commonResources.sound("se_004.mld"), 100, 0);
        pressButton(window, 1);
        return CLOSE;
    }

    private static void pressButton(EventInfoWindow window, int button) {
        int x = window.yesNoButtons[button].x;
        int y = window.yesNoButtons[button].y;
        window.yesNoButtons[button].setPosition(x + 2, y + 2);
    }

    /** Highlight one button and play the move sound if the cursor moves. */
    private static void selectSaveButton(EventInfoWindow window, int cursorX, String yesImage, String noImage) {
        if (window.yesNoCursor.x != cursorX) {
            AudioPlayer.play(1, GameCanvas.commonResources.sound("se_018.mld"), 100, 0);
        }

        window.yesNoButtons[0].setImage(GameCanvas.commonResources.image(yesImage));
        window.yesNoButtons[1].setImage(GameCanvas.commonResources.image(noImage));
        window.yesNoCursor.setPosition(cursorX, CURSOR_Y);
    }
}
