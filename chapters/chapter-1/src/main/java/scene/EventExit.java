package scene;

import c.ExternalMediaPlayer;
import c.ExternalStorage;
import c.GameCanvas;
import c.GameScene;
import c.GameStrings;
import c.ResourceArchive;
import c.SceneGraph;
import com.nttdocomo.fs.File;
import nazo.PuzzleArchive;

/**
 * Leaves an event according to the game mode set by its script.
 *
 * Mode 0 returns to the room and mode 1 enters the event selected by
 * CEvent. Mode 2 opens the puzzle selected by CQuestion and mode 3 plays
 * the movie named by the latest PlayMovie. Modes 9 to 12 open the bag
 * menu, the storeroom, the startup logo and the title. Other modes do
 * nothing, so the event stays on its last frame.
 */
final class EventExit {
    private static final int MODE_ROOM = 0;
    private static final int MODE_NEXT_EVENT = 1;
    private static final int MODE_PUZZLE = 2;
    private static final int MODE_MOVIE = 3;

    private EventExit() {
    }

    /**
     * Advance the exit for one update. Return true when the scene should
     * play a movie instead.
     *
     * The scene calls this on every update in its finish state. The room
     * and puzzle exits fade out over several of those updates.
     */
    static boolean finish(EventScene scene, GameCanvas game) {
        SceneGraph graph = game.sceneGraph;
        switch (game.gameState.getGameMode()) {
            case MODE_ROOM:
                if (graph.fadeState == 0) {
                    graph.startFade(0);
                } else if (graph.fadeState == 2) {
                    game.queueScene(RoomScene.getInstance());
                }
                return false;
            case MODE_NEXT_EVENT:
                game.gameState.setScriptContext(0);
                game.queueScene(EventScene.getInstance());
                return false;
            case MODE_PUZZLE:
                openPuzzle(scene, game);
                return false;
            case MODE_MOVIE:
                return true;
            case 9:
                game.queueScene(BagMenuScene.getInstance());
                return false;
            case 10:
                game.queueScene(StoreroomScene.getInstance());
                return false;
            case 11:
                game.queueScene(StartupScene.prepare(false));
                return false;
            case 12:
                game.queueScene(TitleScene.getInstance());
                return false;
            default:
                return false;
        }
    }

    /**
     * Fade out with the overlay, release the event and start the puzzle.
     *
     * The fade request also shows the overlay once the screen is black. If
     * the request flag is clear by then, the first black update shows the
     * overlay and waits. A failed puzzle load leaves the scene to retry on
     * the next update.
     */
    private static void openPuzzle(EventScene scene, GameCanvas game) {
        SceneGraph graph = game.sceneGraph;
        if (graph.fadeState == 0) {
            graph.requestOverlayAfterFade();
            graph.startFade(0);
            return;
        }

        if (graph.fadeState != 2) {
            return;
        }

        if (!graph.showOverlayAfterFade) {
            graph.showOverlay();
            return;
        }

        scene.releaseResources(game);
        String puzzleName = GameStrings.zeroPad(game.gameState.getCurrentPuzzleId(), 3).concat(".dat");
        ResourceArchive puzzleResources = new ResourceArchive();
        if (!puzzleResources.load(new String[]{"nazo.dat", puzzleName})) {
            return;
        }

        byte[] commonPuzzleData = puzzleResources.data("nazo.dat");
        byte[] puzzleData = puzzleResources.data(puzzleName);
        puzzleResources.release();
        System.gc();
        GameScene puzzle = PuzzleArchive.loadPuzzleScene(graph, commonPuzzleData, puzzleData, 0);
        game.queueScene(puzzle);
    }

    /**
     * Play a PlayMovie file with the phone's player.
     *
     * Return true when playback started. A missing file or a failure
     * deletes the file and queues ExternalStorageErrorScene instead.
     */
    static boolean playMovie(GameCanvas game, String fileName) {
        ExternalStorage storage = new ExternalStorage();
        try {
            ExternalMediaPlayer player = new ExternalMediaPlayer();
            File movie = storage.findFile(fileName);
            if (movie == null) {
                storage.deleteFile(fileName);
                game.queueScene(ExternalStorageErrorScene.getInstance());
                return false;
            }

            player.play(movie);
            return true;
        } catch (Exception failure) {
            storage.deleteFile(fileName);
            game.queueScene(ExternalStorageErrorScene.getInstance());
            return false;
        }
    }
}
