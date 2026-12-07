package scene;

import c.GameCanvas;
import c.ImageSprite;
import c.KeyboardInput;
import c.SceneGraph;
import com.nttdocomo.ui.Image;
import java.io.DataInputStream;
import nazo.PuzzleArchive;

/**
 * A puzzle answered by typing one of its accepted strings exactly.
 *
 * The submitted text stays on screen for more than 300 milliseconds before
 * the scene judges it.
 */
public final class TypedAnswerScene extends PuzzleScene {
    /** Time since the player submitted text. Zero while the player types. */
    private int submissionDelayMillis;
    /** Answer keyboard. Null if no layout matched or after release. */
    private KeyboardInput keyboard;
    private SceneGraph sceneGraph;
    private ImageSprite background;
    /** 0 before the first update, 1 while typing, 2 after "pre_return". */
    private int answerState;
    private Image backgroundImage;
    private String[] acceptedAnswers;
    /** Maximum characters the keyboard accepts. Answer layouts need 1 to 4. */
    private int answerLength;

    /** Create an empty scene to receive a parsed puzzle definition. */
    public static TypedAnswerScene create() {
        return new TypedAnswerScene();
    }

    private TypedAnswerScene() {
    }

    @Override
    public void beginAnswer() {
        // The first answer update shows the keyboard. No setup is needed here.
    }

    /**
     * Copy the definition in {@code objects[0]} and create the keyboard.
     *
     * The Shift-JIS code of the first accepted answer's first character
     * chooses the keyboard layout. A code above the last katakana at 0x8396
     * leaves the keyboard null. A first answer that encodes to one byte
     * throws. One object is consumed.
     */
    @Override
    public int loadPuzzleObjects(GameCanvas canvas, Object[] objects) {
        TypedAnswerScene definition = (TypedAnswerScene)objects[0];
        backgroundImage = definition.backgroundImage;
        acceptedAnswers = definition.acceptedAnswers;
        answerLength = definition.answerLength;
        submissionDelayMillis = 0;
        if (background == null) {
            background = ImageSprite.create(backgroundImage);
        }

        byte[] encodedAnswer = null;
        try {
            encodedAnswer = acceptedAnswers[0].getBytes("sjis");
        } catch (Exception failure) {
            // Failed encoding leaves the keyboard unset in the original.
        }

        if (encodedAnswer != null) {
            // The bounds are the last fullwidth digit, Latin letter, hiragana
            // and katakana. They select layouts 6, 5, 3 and 4. The format
            // expects a fullwidth answer with at least two bytes.
            int firstCharacter = encodedAnswer[0] << 8 & 0xFF00 | encodedAnswer[1] & 255;
            if (firstCharacter <= 0x8258) {
                keyboard = KeyboardInput.create(canvas, 6, false, answerLength, false, null);
            } else if (firstCharacter <= 0x829A) {
                keyboard = KeyboardInput.create(canvas, 5, false, answerLength, false, null);
            } else if (firstCharacter <= 0x82F1) {
                keyboard = KeyboardInput.create(canvas, 3, false, answerLength, false, null);
            } else if (firstCharacter <= 0x8396) {
                keyboard = KeyboardInput.create(canvas, 4, false, answerLength, false, null);
            }
        }

        return 1;
    }

    @Override
    public void updateAnswer(GameCanvas canvas) {
        if (answerState == 0) {
            answerState = 1;
        }

        if (answerState == 1) {
            keyboard.setVisible(true);
            if (submissionDelayMillis == 0) {
                forwardInput(canvas);
            }

            if (!keyboard.getSubmittedText().equals("")) {
                submissionDelayMillis += canvas.getFrameDurationMillis();

                // Show the submitted text for more than 300 milliseconds.
                if (submissionDelayMillis > 300) {
                    checkSubmittedAnswer(canvas);
                }
            } else if (pollAnswerMenu(canvas).equals("pre_return")) {
                answerState = 2;
            }
        } else if (answerState == 2 && pollAnswerMenu(canvas).equals("return")) {
            resetAnswer();
        }
    }

    private void forwardInput(GameCanvas canvas) {
        // Each direction key sends its own action. Select confirms. Without
        // Select, key 5 submits and key 2 deletes.
        if (canvas.wasKeyPressed(131072)) {
            keyboard.handleInput(0);
        }
        if (canvas.wasKeyPressed(524288)) {
            keyboard.handleInput(1);
        }
        if (canvas.wasKeyPressed(65536)) {
            keyboard.handleInput(2);
        }
        if (canvas.wasKeyPressed(262144)) {
            keyboard.handleInput(3);
        }
        if (canvas.wasKeyPressed(1048576)) {
            keyboard.handleInput(4);
        } else if (canvas.wasKeyPressed(32)) {
            keyboard.handleInput(5);
        } else if (canvas.wasKeyPressed(4)) {
            keyboard.handleInput(6);
        }
    }

    private void checkSubmittedAnswer(GameCanvas canvas) {
        keyboard.setVisible(false);
        String answer = keyboard.getSubmittedText();
        for (String accepted : acceptedAnswers) {
            if (answer.equals(accepted)) {
                judgeAnswer(canvas, true);
                keyboard.clearText();
                return;
            }
        }

        judgeAnswer(canvas, false);
        keyboard.setInputEnabled(true);
        keyboard.clearText();
        submissionDelayMillis = 0;
    }

    @Override
    public void attachPuzzle(SceneGraph graph) {
        sceneGraph = graph;
        graph.addChildAt(background, PuzzleScene.puzzleLeft, PuzzleScene.puzzleTop);
        graph.addChildAt(keyboard, PuzzleScene.puzzleLeft, PuzzleScene.puzzleTop);
        keyboard.setVisible(false);
    }

    @Override
    public void hidePuzzle() {
        background.setVisible(false);
    }

    /**
     * Hide the keyboard and return to the state before the first answer
     * update. The keyboard keeps any typed text.
     */
    @Override
    public void resetAnswer() {
        if (keyboard != null) {
            keyboard.setVisible(false);
        }
        answerState = 0;
    }

    @Override
    public void showPuzzle() {
        background.setVisible(true);
    }

    @Override
    public void releasePuzzle() {
        sceneGraph.removeChild(background);
        background.release();
        background = null;
        backgroundImage.dispose();
        backgroundImage = null;
        acceptedAnswers = null;

        // This scene only detaches the keyboard in the original lifecycle.
        // KeyboardInput.release() would also release its private image archive.
        keyboard.detach();
        keyboard = null;
        sceneGraph = null;
    }

    /**
     * Read a typed-answer object from the puzzle archive.
     *
     * The stream holds an ignored int and an image index. A string count
     * precedes the accepted Shift-JIS strings. The answer length comes last.
     * Return null if decoding fails. The caller owns the stream. The scene
     * later disposes the referenced image through releasePuzzle.
     */
    public static Object readDefinition(PuzzleArchive archive, DataInputStream input) {
        TypedAnswerScene definition = create();
        try {
            archive.readInt(input);
            int imageIndex = archive.readInt(input);
            definition.backgroundImage = archive.imageAt(imageIndex);
            definition.acceptedAnswers = new String[archive.readInt(input)];
            for (int answer = 0; answer < definition.acceptedAnswers.length; answer++) {
                definition.acceptedAnswers[answer] = archive.readString(input);
            }
            definition.answerLength = archive.readInt(input);
        } catch (Exception failure) {
            return null;
        }

        return definition;
    }
}
