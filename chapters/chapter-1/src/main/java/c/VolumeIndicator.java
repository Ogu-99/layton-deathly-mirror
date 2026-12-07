package c;

/**
 * The speaker icon that appears when the pound key toggles mute.
 *
 * The icon fills the bottom right corner of the 240 by 240 screen. It
 * hides itself on the 21st update after a press. The update that saw the
 * press counts as the first. The game loop calls {@link #update} once per
 * input poll. One frame can contain several polls.
 * See {@link GameScene#update}.
 */
final class VolumeIndicator {
    // DoJa key mask bit 11 is the pound key.
    private static final int POUND_KEY = 2048;
    // Pixel position of the 32 by 32 icon's top right corner.
    private static final int RIGHT_X = 240;
    private static final int TOP_Y = 208;

    private final ImageSprite sprite;
    // Updates counted since the latest press while the icon is visible.
    private int shownFrames = 0;

    /** Create the hidden icon and attach it to the scene graph. */
    VolumeIndicator(SceneGraph graph, ResourceArchive resources) {
        sprite = ImageSprite.create(resources.image("syouon0.gif"));
        sprite.setAlignment(2);
        sprite.setVisible(false);
        graph.addChildAt(sprite, RIGHT_X, TOP_Y);
    }

    /**
     * Toggle mute on a pound-key press and keep the icon current.
     *
     * A press shows the icon and restarts its display count. The press also
     * reattaches the icon as the frontmost child of the scene graph. While
     * the icon is visible it shows {@code syouon0.gif} at volume level 0 and
     * {@code syouon1.gif} at any other level.
     */
    void update(GameCanvas canvas, SceneGraph graph, ResourceArchive resources) {
        if (canvas.wasKeyPressed(POUND_KEY)) {
            String imageName = AudioPlayer.toggleMute() == 0 ? "syouon0.gif" : "syouon1.gif";
            sprite.setImage(resources.image(imageName));
            graph.setChildDrawOrder(sprite, 0);
            sprite.setVisible(true);
            shownFrames = 0;
            graph.addChildAt(sprite, RIGHT_X, TOP_Y);
        }

        if (sprite.isVisible()) {
            shownFrames++;
            if (shownFrames > 20) {
                shownFrames = 0;
                sprite.setVisible(false);
            }

            String imageName = AudioPlayer.getVolumeLevel() == 0 ? "syouon0.gif" : "syouon1.gif";
            sprite.setImage(resources.image(imageName));
        }
    }
}
