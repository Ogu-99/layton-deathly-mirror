package c;

/** Frame scheduling for one chapter canvas on its application thread. */
final class GameLoop {
    // The phone game targets 20 frames per second.
    private static final int FRAME_MILLIS = 50;
    // Longer pauses are loading or suspension rather than animation time.
    private static final int MAX_ANIMATION_STEP_MILLIS = 500;

    private final GameCanvas canvas;
    private final SceneDirector scenes = new SceneDirector();
    private int frameDurationMillis;

    GameLoop(GameCanvas canvas) {
        this.canvas = canvas;
    }

    void queueScene(GameScene scene) {
        scenes.queue(scene);
    }

    int getFrameDurationMillis() {
        return frameDurationMillis;
    }

    /**
     * Initialize the game, then run frames until the host ends the thread.
     *
     * Each frame updates scenes, draws and waits for the 50 ms boundary.
     * The method does not return.
     */
    void run() {
        canvas.initializeGame();
        frameDurationMillis = 0;
        while (true) {
            long startedAtMillis = canvas.beginFrame();
            boolean sceneChanged = updateScene();
            canvas.renderFrame();
            long elapsedMillis = waitForFrameBoundary(startedAtMillis);
            frameDurationMillis = animationStep(elapsedMillis, sceneChanged);
            canvas.updateIdleBacklight();
        }
    }

    /**
     * Poll input and update the scene until the frame is ready to draw.
     *
     * Each pass polls input again before it applies transitions or updates
     * the scene. Return true when a pass entered a new scene. That pass
     * skips the scene update.
     */
    private boolean updateScene() {
        do {
            canvas.updateInputAndServices();
            if (scenes.applyPending(canvas)) {
                return true;
            }
        } while (!scenes.updateCurrent(canvas));

        return false;
    }

    /**
     * Return elapsed milliseconds or the normal 50 ms animation step.
     *
     * A scene transition discards elapsed time. Negative intervals and
     * pauses longer than 500 ms also use the normal step.
     */
    static int animationStep(long elapsedMillis, boolean sceneChanged) {
        if (sceneChanged || elapsedMillis < 0 || elapsedMillis > MAX_ANIMATION_STEP_MILLIS) {
            return FRAME_MILLIS;
        }

        return (int) elapsedMillis;
    }

    /**
     * Sleep in 1 ms steps until 50 ms have passed since the frame started.
     *
     * Return the elapsed milliseconds. A clock that moves backward ends the
     * wait at once with a negative result.
     */
    private static long waitForFrameBoundary(long startedAtMillis) {
        long elapsedMillis;
        do {
            try {
                Thread.sleep(1L);
            } catch (InterruptedException ignored) {
                // The phone loop keeps running if a host wakes its sleep.
            }
            elapsedMillis = System.currentTimeMillis() - startedAtMillis;
        } while (elapsedMillis >= 0 && elapsedMillis < FRAME_MILLIS);

        return elapsedMillis;
    }
}
