package scene;

import c.GameCanvas;
import c.KeyboardInput;
import c.SceneGraph;

/**
 * Player-name keyboard state of the event scene.
 *
 * No command or state change enters this state in chapter 1. The code is
 * kept because the original scene contains it. Submitting a name stores it
 * in the save data and fades out. The keyboard is then removed. Nothing
 * leaves the state, so the next update creates a new keyboard.
 */
final class EventNameEntry {
    private static final int LEFT_KEY = 1 << 16;
    private static final int UP_KEY = 1 << 17;
    private static final int RIGHT_KEY = 1 << 18;
    private static final int DOWN_KEY = 1 << 19;
    private static final int CONFIRM_KEY = 1 << 20;

    /**
     * Masks for the digit keys 5 and 2. The keyboard uses them to submit
     * and delete.
     */
    private static final int SUBMIT_KEY = 32;
    private static final int DELETE_KEY = 4;

    /** Key masks in KeyboardInput action order, from action 0 to 6. */
    private static final int[] ACTION_KEYS = {
        UP_KEY,
        DOWN_KEY,
        LEFT_KEY,
        RIGHT_KEY,
        CONFIRM_KEY,
        SUBMIT_KEY,
        DELETE_KEY
    };

    private KeyboardInput keyboard;

    /** Create the keyboard on the first update, then forward each key. */
    void update(GameCanvas game, SceneGraph graph) {
        if (this.keyboard == null) {
            // Rough English: "Please enter your own name." The [br] tag is
            // a line break and [end] stops drawing.
            this.keyboard = KeyboardInput.create(game, 0, true, 0, true, "あなた自身の[br]名前を入れてください。[end]");
            graph.addChildAt(this.keyboard, 0, 0);
            graph.startFade(1);
            return;
        }

        // Every pressed key is forwarded. None takes priority.
        for (int action = 0; action < ACTION_KEYS.length; action++) {
            if (game.wasKeyPressed(ACTION_KEYS[action])) {
                this.keyboard.handleInput(action);
            }
        }

        if (!this.keyboard.getSubmittedText().equals("")) {
            game.saveData.setPlayerName(this.keyboard.getSubmittedText());
            graph.startFade(0);
            this.keyboard.clearText();
        }

        if (graph.fadeState == 2) {
            this.keyboard.setVisible(false);
            graph.removeChild(this.keyboard);
            this.keyboard.release();
            this.keyboard = null;
        }
    }

    /** Remove and release a keyboard left open when the scene exits. */
    void release(SceneGraph graph) {
        if (this.keyboard != null) {
            graph.removeChild(this.keyboard);
            this.keyboard.release();
            this.keyboard = null;
        }
    }
}
