package scene;

import c.AudioPlayer;
import c.GameCanvas;
import c.SceneGraph;
import nazo.PuzzleItemGroup;

/**
 * A puzzle answered by choosing one of several on-screen buttons.
 *
 * Results "true" and "false" judge the answer. Any other chosen result only
 * plays the select sound. Unlike the other answer scenes this one is a
 * single shared instance. Its menu result is not reset between puzzles.
 */
public final class ChoiceAnswerScene extends PuzzleScene {
    private static ChoiceAnswerScene instance = null;

    private PuzzleItemGroup buttons = null;

    /**
     * The latest result from the shared answer menu. While it is nonempty
     * the menu keeps receiving input instead of the buttons.
     */
    private String menuResult = "";

    /** Return the shared scene, creating it on first use. */
    public static ChoiceAnswerScene getInstance() {
        if (instance == null) {
            instance = new ChoiceAnswerScene();
        }

        return instance;
    }

    @Override
    public void beginAnswer() {
        // The buttons are already active. No setup is needed here.
    }

    private ChoiceAnswerScene() {
    }

    /**
     * Take the button group in {@code objects[0]} and give its buttons the
     * cursor image. One object is consumed.
     */
    @Override
    public int loadPuzzleObjects(GameCanvas canvas, Object[] objects) {
        buttons = (PuzzleItemGroup)objects[0];
        buttons.setCursorImage(super.cursorImage);
        return 1;
    }

    @Override
    public void updateAnswer(GameCanvas canvas) {
        if (!menuResult.equals("")) {
            menuResult = pollAnswerMenu(canvas);
            return;
        }

        String choice = this.selectFromMenu(canvas, buttons);
        if (choice.equals("")) {
            menuResult = pollAnswerMenu(canvas);
            return;
        }

        AudioPlayer.play(1, super.sounds[1], 100);
        if (choice.equals("true")) {
            judgeAnswer(canvas, true);
        } else if (choice.equals("false")) {
            judgeAnswer(canvas, false);
        }
    }

    @Override
    public void attachPuzzle(SceneGraph graph) {
        buttons.attach(graph, PuzzleScene.puzzleLeft, PuzzleScene.puzzleTop);
    }

    @Override
    public void resetAnswer() {
        buttons.reset();
    }

    @Override
    public void hidePuzzle() {
        buttons.hideCursors();
        buttons.hide();
    }

    @Override
    public void showPuzzle() {
        buttons.show();
    }

    @Override
    public void releasePuzzle() {
        if (buttons != null) {
            buttons.release();
            buttons = null;
        }
    }
}
