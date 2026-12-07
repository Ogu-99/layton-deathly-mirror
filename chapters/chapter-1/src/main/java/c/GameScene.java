package c;

/** A chapter screen whose lifecycle is owned by the game loop. */
public interface GameScene {
    /** Prepare scene resources and drawing nodes before the first update. */
    void enter(GameCanvas canvas);

    /**
     * Advance scene logic using the canvas's current input.
     *
     * Return true when the frame is ready to draw. Return false to poll
     * input and update again before drawing or waiting for the next frame.
     * A transition requested here is applied at the start of the next
     * update pass. That pass can run in the same frame when this method
     * returns false.
     */
    boolean update(GameCanvas canvas);

    /** Remove this scene's drawing nodes and release its resources. */
    void leave(GameCanvas canvas);
}
