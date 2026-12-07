package c;

/** Scene lifecycle and the chapter's two pending transition slots. */
final class SceneDirector {
    private GameScene currentScene;
    private GameScene pendingScene;
    private GameScene followingScene;

    /** Keep the first request and the latest request that follows it. */
    void queue(GameScene scene) {
        if (pendingScene == null) {
            pendingScene = scene;
        } else {
            followingScene = scene;
        }
    }

    /**
     * Apply waiting transitions. Return whether a scene was entered.
     *
     * The pending slot stays set while the first scene enters. A request
     * made during that entry therefore goes to the following slot and
     * enters right after the first scene.
     */
    boolean applyPending(GameCanvas canvas) {
        if (pendingScene == null) {
            return false;
        }

        switchTo(pendingScene, canvas);
        pendingScene = null;
        if (followingScene != null) {
            switchTo(followingScene, canvas);
            followingScene = null;
        }

        return true;
    }

    /** Update the current scene and return its ready-to-draw result. */
    boolean updateCurrent(GameCanvas canvas) {
        return currentScene.update(canvas);
    }

    private void switchTo(GameScene nextScene, GameCanvas canvas) {
        if (currentScene != null) {
            try {
                currentScene.leave(canvas);
            } catch (Throwable error) {
                // A failed scene release must not prevent the next entry.
                error.printStackTrace(System.err);
            }
            System.gc();
        }

        nextScene.enter(canvas);
        currentScene = nextScene;
    }
}
