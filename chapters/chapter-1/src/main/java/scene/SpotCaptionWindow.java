package scene;

import c.GameCanvas;
import c.ImageSprite;
import c.MarkupText;

/**
 * The small window that shows a caption spot's remark during investigation.
 *
 * The window holds a speaker portrait, the remark and an animated
 * indicator.
 * {@link RoomInvestigationScene} recreates its sprites on every entry.
 */
final class SpotCaptionWindow {
    private ImageSprite window;
    private ImageSprite speakerPortrait;
    private MarkupText text;
    private ImageSprite continueIndicator;

    /** Build the hidden window. Attach it later with {@link #attach}. */
    void create() {
        speakerPortrait = ImageSprite.create(GameCanvas.commonResources.image("c00_bg_0.gif"));
        // A full-width space stands in until a caption is chosen.
        text = MarkupText.create("　");
        continueIndicator = ImageSprite.create(GameCanvas.commonResources.image("i_event4.gif"));
        continueIndicator.startSheetAnimation(0, 0, 14, 14);
        window = ImageSprite.create(GameCanvas.commonResources.image("win_small2.gif"));
        window.addChildAt(speakerPortrait, 14, 11);
        window.addChildAt(text, 52, 4);
        int indicatorX = window.getWidth() - continueIndicator.getWidth() - 3;
        int indicatorY = window.getHeight() - continueIndicator.getHeight() - 3;
        window.addChildAt(continueIndicator, indicatorX, indicatorY);
        window.setVisible(false);
        window.startTimedFadeWithChildren(0, 4);
    }

    /** Center the window on the room background. */
    void attach(ImageSprite background) {
        int windowX = (background.getWidth() - window.getWidth()) / 2;
        int windowY = background.getHeight() / 2 - window.getHeight() / 2;
        background.addChildAt(window, windowX, windowY);
    }

    /**
     * Set the remark and the speaker portrait without showing the window.
     *
     * For captions the spot's event ID names the speaker. Zero shows
     * c00_bg_0.gif and other values show c01_bg_0.gif. The portraits in
     * those images show Layton and Luke.
     */
    void setContent(String caption, int speakerId) {
        text.setText(caption + "[end]");
        if (speakerId == 0) {
            speakerPortrait.setImage(GameCanvas.commonResources.image("c00_bg_0.gif"));
        } else {
            speakerPortrait.setImage(GameCanvas.commonResources.image("c01_bg_0.gif"));
        }
    }

    /** Start the four-update fade-in after {@link #setContent}. */
    void fadeIn() {
        window.startTimedFadeWithChildren(1, 4);
        window.setVisible(true);
    }

    void fadeOut() {
        window.startTimedFadeWithChildren(0, 4);
    }

    /** Detach the window and its children from the background. */
    void detach(ImageSprite background) {
        window.removeChild(continueIndicator);
        continueIndicator = null;
        window.removeChild(speakerPortrait);
        speakerPortrait = null;
        window.removeChild(text);
        text = null;
        background.removeChild(window);
        window = null;
    }
}
