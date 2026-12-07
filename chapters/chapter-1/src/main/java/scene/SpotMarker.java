package scene;

import c.DrawableNode;
import c.GameCanvas;
import c.ImageSprite;

/**
 * The marker that jumps above an event spot before its event starts.
 *
 * Event spots use the exclamation mark in i_event0.gif. Discovery spots use
 * hakken.gif ("discovery"). The marker moves away from its target and then
 * back. {@link RoomInvestigationScene} recreates the sprites on every entry.
 */
final class SpotMarker {
    private ImageSprite eventMarker;
    private ImageSprite discoveryMarker;
    private DrawableNode movingMarker;
    private int[] target;
    private int moveFrames;
    // True while the marker moves away from its target. It then moves back.
    private boolean leavingTarget;

    /** Create both hidden markers and attach them to the room background. */
    void create(ImageSprite background) {
        eventMarker = ImageSprite.create(GameCanvas.commonResources.image("i_event0.gif"));
        eventMarker.setVisible(false);
        background.addChild(eventMarker);
        discoveryMarker = ImageSprite.create(GameCanvas.commonResources.image("hakken.gif"));
        discoveryMarker.setVisible(false);
        background.addChild(discoveryMarker);
    }

    void resetMovement() {
        leavingTarget = false;
    }

    /**
     * Raise the event marker 50 pixels over five updates and bring it back.
     *
     * The marker is centered on the caption anchor. This changes anchor[0].
     */
    void startEvent(int[] anchor) {
        target = anchor;
        target[0] = target[0] - eventMarker.getWidth() / 2;
        eventMarker.setPosition(target[0], target[1]);
        moveFrames = 5;
        startMove(eventMarker, -50);
        leavingTarget = true;
    }

    /**
     * Raise the discovery marker 7 pixels over three updates and bring it back.
     *
     * The marker sits centered above the caption anchor. This changes the
     * anchor array.
     */
    void startDiscovery(int[] anchor) {
        target = anchor;
        target[0] = target[0] - discoveryMarker.getWidth() / 2;
        target[1] = target[1] - discoveryMarker.getHeight();
        discoveryMarker.setPosition(target[0], target[1]);
        moveFrames = 3;
        startMove(discoveryMarker, -7);
        leavingTarget = true;
    }

    /**
     * Advance the movement. Return true once both legs are complete.
     *
     * Every later call also returns true.
     */
    boolean advance() {
        if (!movingMarker.advanceMove()) {
            return false;
        }

        if (leavingTarget) {
            leavingTarget = false;
            startMove(movingMarker, 0);
            return false;
        }

        return true;
    }

    void hide() {
        movingMarker.setVisible(false);
    }

    /** Detach both markers and drop the sprites. */
    void detach(ImageSprite background) {
        background.removeChild(eventMarker);
        eventMarker = null;
        background.removeChild(discoveryMarker);
        discoveryMarker = null;
    }

    void forgetMovingMarker() {
        movingMarker = null;
    }

    /** Show a marker and move it to the target, offsetY pixels lower. */
    private void startMove(DrawableNode marker, int offsetY) {
        movingMarker = marker;
        movingMarker.startMove(target[0], target[1] + offsetY, moveFrames);
        movingMarker.setVisible(true);
    }
}
