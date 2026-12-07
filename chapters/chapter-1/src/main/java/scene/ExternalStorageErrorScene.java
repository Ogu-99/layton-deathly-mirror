package scene;

import c.GameCanvas;
import c.GameScene;
import c.SceneGraph;
import com.nttdocomo.ui.IApplication;

/**
 * A fatal screen for a microSD read failure that exits the application.
 *
 * {@code EventExit} queues this scene when an external movie file is missing
 * or its playback fails. The screen fades in and shows the message-only
 * microSD read error from {@code DialogText}. Confirming that message
 * terminates the application.
 */
public final class ExternalStorageErrorScene implements GameScene {
    /** The microSD read error number for {@code pollSystemDialog}. */
    private static final int READ_ERROR_DIALOG = 4;

    private static ExternalStorageErrorScene instance;

    private ExternalStorageErrorScene() {
    }

    /** Return the shared scene. It is created on first use. */
    public static ExternalStorageErrorScene getInstance() {
        if (instance == null) {
            instance = new ExternalStorageErrorScene();
        }

        return instance;
    }

    @Override
    public void enter(GameCanvas canvas) {
    }

    @Override
    public boolean update(GameCanvas canvas) {
        SceneGraph graph = canvas.sceneGraph;
        if (graph.fadeState == 0) {
            // A message-only dialog returns null once the player confirms it.
            if (canvas.pollSystemDialog(READ_ERROR_DIALOG) == null) {
                IApplication.getCurrentApp().terminate();
            }
        } else if (graph.fadeState == 2) {
            graph.startFade(1);
        } else if (graph.fadeState == 3) {
            // The dialog appears during the fade-in. A confirmation in this
            // state is ignored. Only the idle state can exit.
            canvas.pollSystemDialog(READ_ERROR_DIALOG);
        }

        return true;
    }

    @Override
    public void leave(GameCanvas canvas) {
    }
}
