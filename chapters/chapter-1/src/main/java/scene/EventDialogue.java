package scene;

import c.AnimatedSprite;
import c.AudioPlayer;
import c.GameCanvas;
import c.ImageSprite;
import c.MarkupText;
import c.ResourceArchive;
import c.SceneGraph;
import c.VibrationController;

/**
 * Speech balloon for TextWindow commands and its inline markup commands.
 *
 * The balloon sits at the bottom of the screen with a name plate and an
 * animated next-page icon. While text reveals, the speaking character's
 * animation plays. A short sound on channel 2 accompanies each page.
 * Inline Voice tags play voice clips on channel 3 and lip-sync a portrait.
 *
 * The scene creates the nodes on entry and releases them on exit. The
 * controller object itself lives as long as the scene.
 */
final class EventDialogue {
    private static final int CONFIRM_KEY = 1 << 20;

    /** Name plates are 62 by 14 pixel cells, five per row. */
    private static final int NAME_PLATE_WIDTH = 62;
    private static final int NAME_PLATE_HEIGHT = 14;
    private static final int NAME_PLATES_PER_ROW = 5;

    /** Speaker IDs from 39 have no name plate. */
    private static final int FIRST_UNNAMED_SPEAKER = 39;

    private ImageSprite balloon;
    private ImageSprite tail;
    private ImageSprite namePlateFrame;
    private ImageSprite namePlate;
    private ImageSprite nextIcon;
    private MarkupText text;

    /** Create the hidden balloon and add it to the scene graph. */
    void create(SceneGraph graph, ResourceArchive windowResources) {
        this.nextIcon = ImageSprite.create(windowResources.image("i_event4.gif"));
        this.nextIcon.startSheetAnimation(0, 0, 14, 14);
        this.balloon = ImageSprite.create(windowResources.image("intro_balloon.gif"));
        this.balloon.setSourceRegion(0, 0, 240, 64);
        this.tail = ImageSprite.create(windowResources.image("intro_balloon.gif"));
        this.tail.setSourceRegion(0, 64, 240, 10);
        this.balloon.addChild(this.tail);
        this.namePlateFrame = ImageSprite.create(windowResources.image("na_plate_waku.gif"));
        this.namePlate = ImageSprite.create(windowResources.image("na_plate_name.gif"));
        this.namePlate.setSourceRegion(0, 0, NAME_PLATE_WIDTH, NAME_PLATE_HEIGHT);
        this.text = MarkupText.create(" [end]");
        this.balloon.addChildAt(this.namePlateFrame, 2, -7);
        this.balloon.addChildAt(this.text, 18, 18);
        this.balloon.addChildAt(this.namePlate, 2, -6);
        int iconX = this.balloon.getWidth() - this.nextIcon.getWidth() - 3;
        int iconY = this.balloon.getHeight() - this.nextIcon.getHeight() - 3;
        this.balloon.addChildAt(this.nextIcon, iconX, iconY);
        this.nextIcon.setVisible(false);
        this.balloon.startTimedFadeWithChildren(0, 1);
        graph.addChildAt(this.balloon, 0, 176);
    }

    /**
     * Set the tail, name plate and text for a TextWindow command.
     *
     * The tail image has 10-pixel strips. Side 0 uses the strip at y 74 and
     * side 1 the strip at y 64. Side 2 hides the tail. Speaker IDs from 39
     * hide the name plate.
     */
    void show(int speakerSide, int speakerId, String markup) {
        if (speakerSide == 2) {
            this.tail.setVisible(false);
        } else {
            this.tail.setSourceRegion(0, 74 - speakerSide * 10, 240, 10);
            this.tail.setVisible(true);
        }

        if (speakerId >= FIRST_UNNAMED_SPEAKER) {
            this.namePlateFrame.setVisible(false);
            this.namePlate.setVisible(false);
        } else {
            this.namePlateFrame.setVisible(true);
            this.namePlate.setVisible(true);
            int column = speakerId % NAME_PLATES_PER_ROW;
            int row = speakerId / NAME_PLATES_PER_ROW;
            this.namePlate.setSourceRegion(
                column * NAME_PLATE_WIDTH,
                row * NAME_PLATE_HEIGHT,
                NAME_PLATE_WIDTH,
                NAME_PLATE_HEIGHT
            );
        }

        this.text.setText(markup);
    }

    /**
     * Fade the balloon in. Return true once the fade has finished.
     *
     * Completion restarts the speaker's animation and page sound when
     * {@code animateSpeaker} is set. Failures there are ignored.
     */
    boolean updateOpening(SceneGraph graph, EventSprites sprites, int speakerId, boolean animateSpeaker) {
        if (this.balloon.fadeState == 0) {
            this.balloon.startFadeWithChildren(1);
            this.balloon.setVisible(true);
            graph.setChildDrawOrder(this.balloon, 0);
            return false;
        }

        if (this.balloon.fadeState != 4) {
            return false;
        }

        try {
            if (animateSpeaker) {
                int slot = sprites.find(speakerId);
                if (slot >= 0) {
                    sprites.get(slot).setPlayback(EventSprites.RESTART_LOOP);
                }

                playPageSound();
            }

            this.nextIcon.setVisible(false);
            this.nextIcon.setAlpha(0);
        } catch (Exception failure) {
            // The original ignores failures here.
        }

        return true;
    }

    /** Fade the balloon out. Return true once it is hidden. */
    boolean updateClosing() {
        if (this.balloon.fadeState == 0) {
            this.balloon.startFadeWithChildren(0);
        } else if (this.balloon.fadeState == 2) {
            this.nextIcon.setVisible(false);
            return true;
        }

        return false;
    }

    /**
     * Reveal text, run inline commands and page on the confirm key.
     *
     * Return true when the confirm key is pressed on the last page.
     */
    boolean updateReading(
        GameCanvas game,
        EventSprites sprites,
        int speakerId,
        boolean animateSpeaker,
        ResourceArchive eventResources
    ) {
        sprites.updateVoice();
        if (this.nextIcon.fadeState == 2 && this.nextIcon.isVisible()) {
            this.nextIcon.setVisible(false);
        }

        String[] command = this.text.getPendingCommand();
        if (command != null) {
            this.runInlineCommand(command, sprites, speakerId, animateSpeaker, eventResources);
        }

        if (this.text.isRevealComplete()) {
            this.pauseForReader(sprites, speakerId, animateSpeaker);
        }

        if (!game.wasKeyPressed(CONFIRM_KEY)) {
            return false;
        }

        if (!this.text.advance()) {
            return true;
        }

        if (animateSpeaker) {
            int slot = sprites.find(speakerId);
            if (slot >= 0) {
                int playback = playsTalkOnce() ? EventSprites.RESTART_ONCE_HOLD : EventSprites.RESTART_LOOP;
                sprites.get(slot).setPlayback(playback);
            }

            playPageSound();
        }

        this.nextIcon.startFade(0);
        return false;
    }

    /**
     * Handle a command tag that paused the text.
     *
     * KeyWait stays pending until the reader pages on. Other known tags are
     * acknowledged at once. Unknown tags stay pending.
     */
    private void runInlineCommand(
        String[] command,
        EventSprites sprites,
        int speakerId,
        boolean animateSpeaker,
        ResourceArchive eventResources
    ) {
        String name = command[0];
        if (name.equals("KeyWait")) {
            this.pauseForReader(sprites, speakerId, animateSpeaker);
        } else if (name.equals("ChangeAnime")) {
            this.restartSpeaker(sprites, speakerId, Integer.parseInt(command[1]), EventSprites.RESTART_LOOP);
            this.text.advance();
        } else if (name.equals("ChangeLimitAnime")) {
            this.restartSpeaker(sprites, speakerId, Integer.parseInt(command[1]), EventSprites.RESTART_ONCE_HOLD);
            this.text.advance();
        } else if (name.equals("Vibe")) {
            VibrationController.start(Integer.parseInt(command[1]));
            this.text.advance();
        } else if (name.equals("Voice")) {
            sprites.restOtherVoiceSprite(speakerId);
            AudioPlayer.play(3, eventResources.sound(command[1]), 100);
            this.text.advance();
            sprites.startVoice(speakerId, command[2]);
        }
    }

    private void restartSpeaker(EventSprites sprites, int speakerId, int animation, int playback) {
        int slot = sprites.find(speakerId);
        if (slot >= 0) {
            sprites.get(slot).setAnimation(animation);
            sprites.get(slot).setPlayback(playback);
        }
    }

    /**
     * Fade in the next-page icon if it is hidden.
     *
     * With {@code animateSpeaker} set, the method also stops the page sound.
     * The speaker then freezes on its last frame unless
     * {@link #stopsWithText} returns false.
     */
    private void pauseForReader(EventSprites sprites, int speakerId, boolean animateSpeaker) {
        if (animateSpeaker) {
            int slot = sprites.find(speakerId);
            if (slot >= 0) {
                AnimatedSprite speaker = sprites.get(slot);
                if (stopsWithText(speakerId, speaker.getAnimation())) {
                    speaker.setPlayback(0);
                    speaker.seekLastFrame();
                }
            }

            AudioPlayer.stop(2);
        }

        if (!this.nextIcon.isVisible()) {
            this.nextIcon.setVisible(true);
            this.nextIcon.startFade(1);
        }
    }

    private static void playPageSound() {
        AudioPlayer.play(2, GameCanvas.commonResources.sound("se_041.mld"), 100);
    }

    /**
     * Return whether the speaker's animation stops when the text finishes.
     *
     * Only character 2 with animation 10 keeps playing. No reason for that
     * exception is recorded.
     */
    private static boolean stopsWithText(int characterId, int animation) {
        return characterId != 2 || animation != 10;
    }

    /**
     * Return whether a new page plays the talk animation once.
     *
     * The result is fixed at false. A new page always restarts the loop.
     */
    private static boolean playsTalkOnce() {
        return false;
    }

    /** Detach the balloon nodes and drop the references. */
    void release(SceneGraph graph) {
        this.balloon.removeChild(this.tail);
        this.tail = null;
        this.balloon.removeChild(this.namePlateFrame);
        this.namePlateFrame = null;
        this.balloon.removeChild(this.namePlate);
        this.namePlate = null;
        this.balloon.removeChild(this.nextIcon);
        this.nextIcon = null;
        this.balloon.removeChild(this.text);
        this.text = null;
        graph.removeChild(this.balloon);
        this.balloon = null;
    }
}
