package c;

import com.nttdocomo.ui.IApplication;

/** DoJa lifecycle entry point for the chapter's game canvas. */
public final class Main extends IApplication {
    /** Start the frame loop on the application thread. */
    @Override
    public void start() {
        GameCanvas.getInstance().runLoop();
    }

    /** Restore input and audio after the phone host resumes the application. */
    @Override
    public void resume() {
        GameCanvas.getInstance().resumeGame();
    }
}
