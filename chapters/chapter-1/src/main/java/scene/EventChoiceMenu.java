package scene;

import c.AudioPlayer;
import c.EventScript;
import c.GameCanvas;
import c.ImageSprite;
import c.ResourceArchive;
import c.TextLabel;

/**
 * Full-screen option list for the Choice command.
 *
 * The menu replaces the event background with {@code bg_choice.jpg}. Its
 * labels are children of the background node. Options already chosen are
 * green and the cursor row is red. No chapter 1 script uses Choice.
 *
 * The menu keeps its nodes while a choice block repeats. It removes them
 * when the block ends without a matching case. Scene exit also removes
 * them.
 */
final class EventChoiceMenu {
    private static final int UP_KEY = 1 << 17;
    private static final int DOWN_KEY = 1 << 19;
    private static final int CONFIRM_KEY = 1 << 20;
    private static final int ROW_SPACING = 50;

    /** Zero until the menu has been shown for the current command. */
    private int shownStep = 0;
    private ResourceArchive resources;
    private ImageSprite cursor;
    private TextLabel prompt;
    private TextLabel[] options;
    private int selectedIndex = 0;
    private int firstRowY = 0;

    /** Show the menu again on the next update. */
    void restart() {
        this.shownStep = 0;
    }

    /**
     * Show the menu and handle input. Return true when it has faded out.
     *
     * The first menu of a block resets the stored choices and builds the
     * labels. A repeated block shows the existing labels again. A failed
     * load of {@code bg_choice.jpg} returns false and retries on the next
     * update.
     */
    boolean update(GameCanvas game, ImageSprite background, EventScript script) {
        if (this.shownStep == 0) {
            if (this.resources != null) {
                this.showAgain(background);
            } else {
                game.gameState.choices.reset(script.choiceCount);
                this.resources = new ResourceArchive();
                if (!this.resources.load(new String[]{"bg_choice.jpg"})) {
                    return false;
                }

                this.build(background, script);
            }

            this.shownStep = 1;
            game.sceneGraph.startFade(1);
        }

        if (game.sceneGraph.fadeState == 0) {
            this.handleKeys(game, script);
            this.colorOptions(game, script);
        }

        if (game.sceneGraph.fadeState != 2) {
            return false;
        }

        this.cursor.setVisible(false);
        this.prompt.setVisible(false);
        for (int option = 0; option < this.options.length; option++) {
            this.options[option].setVisible(false);
        }

        return true;
    }

    private void showAgain(ImageSprite background) {
        background.setImage(this.resources.image("bg_choice.jpg"));
        this.cursor.setVisible(true);
        this.prompt.setVisible(true);
        for (int option = 0; option < this.options.length; option++) {
            this.options[option].setVisible(true);
        }
    }

    /** Two options start lower than three or more. */
    private void build(ImageSprite background, EventScript script) {
        background.setImage(this.resources.image("bg_choice.jpg"));
        this.firstRowY = script.choiceCount == 2 ? 80 : 55;
        this.cursor = ImageSprite.create(GameCanvas.commonResources.image("i_cur.gif"));
        this.cursor.setFlipMode(5);
        background.addChildAt(this.cursor, 10, this.firstRowY - 1);
        this.prompt = TextLabel.create(script.choicePrompt);
        background.addChildAt(this.prompt, (background.getWidth() - this.prompt.getWidth()) / 2, 15);
        this.options = new TextLabel[script.choiceCount];
        for (int option = 0; option < script.choiceCount; option++) {
            this.options[option] = TextLabel.create(script.choiceOptions[option]);
            background.addChildAt(this.options[option], 23, this.firstRowY + option * ROW_SPACING);
        }

        this.selectedIndex = 0;
    }

    /** Confirm the selection or move the cursor with wrap-around. */
    private void handleKeys(GameCanvas game, EventScript script) {
        if (game.wasKeyPressed(CONFIRM_KEY)) {
            AudioPlayer.play(1, GameCanvas.commonResources.sound("se_011.mld"), 100);
            game.gameState.choices.setSelectedIndex(this.selectedIndex);
            game.gameState.choices.markChosen(this.selectedIndex);
            game.sceneGraph.startFade(0);
        } else if (game.wasKeyPressed(UP_KEY)) {
            AudioPlayer.play(1, GameCanvas.commonResources.sound("se_018.mld"), 100);
            this.selectedIndex--;
            if (this.selectedIndex < 0) {
                this.selectedIndex = script.choiceCount - 1;
            }

            this.moveCursor();
        } else if (game.wasKeyPressed(DOWN_KEY)) {
            AudioPlayer.play(1, GameCanvas.commonResources.sound("se_018.mld"), 100);
            this.selectedIndex++;
            if (this.selectedIndex >= script.choiceCount) {
                this.selectedIndex = 0;
            }

            this.moveCursor();
        }
    }

    private void moveCursor() {
        this.cursor.setPosition(10, this.firstRowY - 1 + this.selectedIndex * ROW_SPACING);
    }

    /**
     * Color options black, chosen ones green and the selected one red.
     *
     * With story flag 18 in a two-option menu, the option other than
     * {@link EventScript#unmarkedChoiceOption} is also green.
     */
    private void colorOptions(GameCanvas game, EventScript script) {
        for (int option = 0; option < script.choiceCount; option++) {
            this.options[option].setColor(0, 0, 0);
            if (game.gameState.choices.chosenValue(option) != 0) {
                this.options[option].setColor(0, 255, 0);
            }

            if (game.gameState.hasStoryFlag(18)
                && script.choiceCount == 2
                && script.unmarkedChoiceOption != option + 1) {
                this.options[option].setColor(0, 255, 0);
            }

            if (this.selectedIndex == option) {
                this.options[option].setColor(255, 0, 0);
            }
        }
    }

    /**
     * Fade the screen out for endChoice. Return true once it is black and
     * the script can continue.
     *
     * The labels and the choice archive are released only when no case
     * matched and the block ended. The background then shows the cursor
     * image instead of the SetBG image. The screen stays black until a
     * later fade-in.
     */
    boolean updateClosing(GameCanvas game, ImageSprite background, EventScript script) {
        if (game.sceneGraph.fadeState == 0) {
            game.sceneGraph.startFade(0);
        }

        if (game.sceneGraph.fadeState != 2) {
            return false;
        }

        if (script.choicePrompt == null) {
            this.detachCursorAndPrompt(background);
            this.detachOptions(background);
            this.resources.release();
            this.resources = null;
            background.setImage(GameCanvas.commonResources.image("i_cur.gif"));
        }

        this.shownStep = 0;
        return true;
    }

    /** Remove any cursor and labels from the background on scene exit. */
    void detach(ImageSprite background) {
        this.detachCursorAndPrompt(background);
        if (this.options != null) {
            this.detachOptions(background);
        }
    }

    private void detachCursorAndPrompt(ImageSprite background) {
        background.removeChild(this.cursor);
        this.cursor = null;
        background.removeChild(this.prompt);
        this.prompt = null;
    }

    /** The option array stays allocated with null entries. */
    private void detachOptions(ImageSprite background) {
        for (int option = 0; option < this.options.length; option++) {
            background.removeChild(this.options[option]);
            this.options[option] = null;
        }
    }

    void releaseResources() {
        if (this.resources != null) {
            this.resources.release();
            this.resources = null;
        }
    }
}
