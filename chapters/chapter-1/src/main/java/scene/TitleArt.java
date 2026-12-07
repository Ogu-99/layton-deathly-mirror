package scene;

import c.GameCanvas;
import c.ImageSprite;
import c.RectangleNode;
import c.ResourceArchive;
import c.SceneGraph;
import c.TextLabel;

/**
 * Title-screen artwork and the intro animation that reveals it.
 *
 * The background holds the characters, logo, copyright, optional chapter
 * title and the "PRESS SELECT KEY" prompt. A separate white rectangle in
 * the scene graph flashes twice during the intro.
 */
final class TitleArt {
    // Step 7 waits for the skip fade-out started by holding Select.
    private static final int STEP_SKIPPING = 7;

    final ImageSprite background;
    private final ImageSprite characters;
    private final ImageSprite titleLogo;
    private final ImageSprite copyright;
    private final TextLabel pressSelectLabel;
    // Null unless the game ID selects a chapter title image.
    private final ImageSprite chapterTitle;
    private final RectangleNode flash;
    private int step = 0;
    // Frames in most intro steps. Milliseconds while the prompt blinks.
    private int timer = 0;

    /**
     * Attach the hidden artwork and then the flash rectangle to the graph.
     *
     * The names come from the title scene's resource batch. Entry 12 is
     * the chapter title image when {@code showsChapterTitle} is true.
     */
    TitleArt(
        GameCanvas canvas,
        SceneGraph graph,
        ResourceArchive resources,
        String[] names,
        boolean showsChapterTitle
    ) {
        this.background = ImageSprite.create(resources.image(names[9]));
        this.characters = ImageSprite.create(resources.image(names[10]));
        this.titleLogo = ImageSprite.create(resources.image(names[11]));
        this.copyright = ImageSprite.create(resources.image(names[13]));
        this.pressSelectLabel = TextLabel.create("PRESS SELECT KEY");
        this.pressSelectLabel.setAlignment(1);
        this.pressSelectLabel.setDecoration(2);
        this.pressSelectLabel.setColor(255, 255, 255);
        this.background.addChildAt(this.pressSelectLabel, this.background.getWidth() / 2, 160);
        this.pressSelectLabel.setVisible(false);
        canvas.method_350(3);
        graph.addChildAt(this.background, 0, 0);

        int charactersX = this.background.getWidth() - this.characters.getWidth();
        int charactersY = this.background.getHeight() - this.characters.getHeight();
        this.background.addChildAt(this.characters, charactersX, charactersY);
        this.background.addChildAt(this.titleLogo, (this.background.getWidth() - this.titleLogo.getWidth()) / 2, 4);
        this.background.addChildAt(this.copyright, 2, 181);
        this.characters.startFade(0);
        this.titleLogo.startFade(0);
        this.copyright.startFade(0);
        this.background.setVisible(false);
        this.characters.setVisible(false);
        this.titleLogo.setVisible(false);
        this.copyright.setVisible(false);
        if (showsChapterTitle) {
            this.chapterTitle = ImageSprite.create(resources.image(names[12]));
            int chapterTitleX = (this.background.getWidth() - this.chapterTitle.getWidth()) / 2;
            this.background.addChildAt(this.chapterTitle, chapterTitleX, 71);
            this.chapterTitle.startFade(0);
            this.chapterTitle.setVisible(false);
        } else {
            this.chapterTitle = null;
        }

        // The title scene never removes this rectangle from the graph.
        this.flash = RectangleNode.create(240, 192, 1, 255, 255, 255, 255);
        graph.addChildAt(this.flash, 0, 0);
        this.flash.setVisible(false);
    }

    /**
     * Advance the intro by one frame. The timers of steps 0 to 5 count
     * frames. Step 6 blinks the prompt forever until Select is held.
     */
    void advance(GameCanvas canvas, SceneGraph graph) {
        if (this.step == 0) {
            this.timer++;
            if (this.timer > 20) {
                this.timer = 0;
                this.step = 1;
                this.background.setVisible(true);
                canvas.sceneGraph.startFade(1);
            }
        } else if (this.step == 1) {
            if (graph.fadeState == 0) {
                this.timer++;
                this.updateFlashes();
            }
        } else if (this.step == 2) {
            this.characters.setVisible(true);
            this.characters.startFade(1);
            this.step = 3;
        } else if (this.step == 3) {
            if (this.characters.fadeState == 0) {
                this.waitFrames(4);
            }
        } else if (this.step == 4) {
            this.fadeInLogo();
            this.step = 5;
        } else if (this.step == 5) {
            if (this.titleLogo.fadeState == 0) {
                this.waitFrames(6);
            }
        } else if (this.step == 6) {
            this.blinkPressSelect(canvas);
        }
    }

    /**
     * Show the white flash for one frame each at timer 21 and 51 of step 1.
     * The timer starts when the fade-in ends. Step 2 follows at timer 61.
     */
    private void updateFlashes() {
        if (this.timer > 60) {
            this.timer = 0;
            this.step = 2;
            this.flash.setVisible(false);
        } else if (this.timer > 51) {
            this.flash.setVisible(false);
        } else if (this.timer > 50) {
            this.flash.setVisible(true);
        } else if (this.timer > 21) {
            this.flash.setVisible(false);
        } else if (this.timer > 20) {
            this.flash.setVisible(true);
        }
    }

    private void waitFrames(int nextStep) {
        this.timer++;
        if (this.timer > 5) {
            this.timer = 0;
            this.step = nextStep;
        }
    }

    private void fadeInLogo() {
        this.titleLogo.setVisible(true);
        this.titleLogo.startFade(1);
        this.copyright.setVisible(true);
        this.copyright.startFade(1);
        if (this.chapterTitle != null) {
            this.chapterTitle.setVisible(true);
            this.chapterTitle.startFade(1);
        }
    }

    /** Show the prompt for the second half of each 1000 ms cycle. */
    private void blinkPressSelect(GameCanvas canvas) {
        this.timer = this.timer + canvas.getFrameDurationMillis();
        if (this.timer >= 500) {
            if (this.timer >= 1000) {
                this.timer = 0;
            }

            this.pressSelectLabel.setVisible(true);
        } else {
            this.pressSelectLabel.setVisible(false);
        }
    }

    /**
     * Skip the intro while Select is held.
     *
     * Holding Select fades the graph out. The key only counts while the
     * screen is fully faded in. Once that fade-out completes, the artwork
     * is shown and the graph fades in. Return true on that frame so the
     * caller can show its menu.
     */
    boolean updateSkip(GameCanvas canvas, SceneGraph graph) {
        boolean revealed = false;
        if (this.step == STEP_SKIPPING && graph.fadeState == 2) {
            this.flash.setVisible(false);
            this.background.setVisible(true);
            this.characters.setVisible(true);
            this.characters.startFade(1);
            this.fadeInLogo();
            this.pressSelectLabel.setVisible(false);
            graph.startFade(1);
            this.step = 0;
            revealed = true;
        }

        if (canvas.isKeyHeld(1048576) && graph.fadeState == 0) {
            graph.startFade(0);
            this.step = STEP_SKIPPING;
        }

        return revealed;
    }
}
