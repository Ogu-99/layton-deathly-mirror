package scene;

import c.AudioPlayer;
import c.GameCanvas;
import c.GameScene;
import c.ImageSprite;
import c.MobileSiteClient;
import c.ResourceArchive;
import c.SceneGraph;
import com.nttdocomo.ui.Graphics;
import com.nttdocomo.ui.IApplication;
import com.nttdocomo.ui.PhoneSystem;

/**
 * Loads the resource indexes and shows the LEVEL-5 logo before the title.
 *
 * A cold start loads the indexes and common assets and can show a system
 * dialog on failure. A return to the title skips loading and waits about
 * 20 frames before showing the logo.
 */
public final class StartupScene implements GameScene {
    private static final int STATE_LOAD_ARCHIVES = -2;
    private static final int STATE_LOAD_LOGO = -1;
    private static final int STATE_SHOW_LOGO = 0;
    private static final int STATE_FATAL_DIALOG = 66;
    private static final int STATE_RESTART_DELAY = 88;
    private static final int STATE_EXIT = 99;

    // System dialog numbers from DialogText.SYSTEM_DIALOGS.
    private static final int LOW_BATTERY_DIALOG = 2;
    private static final int ICON_SETTING_DIALOG = 9;

    private static final StartupScene INSTANCE = new StartupScene();
    private static boolean coldStart;
    private int state;
    private ImageSprite logo;
    private boolean logoSoundPending = true;
    private int restartDelayFrames;
    private ResourceArchive resources;
    private int stateElapsedMillis;
    // Zero when no system dialog is shown.
    private int dialogNumber;
    private boolean retryAfterFadeOut;
    // Archive progress read at a cold start.
    // See GameCanvas.readArchiveProgress.
    private int storedArchiveProgress;

    private StartupScene() {
    }

    /**
     * Return the shared scene configured for the next entry.
     *
     * Pass true at application start to load the archives. Pass false to
     * return to the title with the resources already loaded.
     */
    public static StartupScene prepare(boolean loadArchives) {
        coldStart = loadArchives;
        return INSTANCE;
    }

    @Override
    public final void enter(GameCanvas canvas) {
        // TitleScene derives the chapter title image from the game ID
        // (2041 minus 2040 gives font_title1.gif).
        canvas.setGameId(2041);
        canvas.setServiceId(1000);
        MobileSiteClient.field_636 = false;
        if (coldStart) {
            MobileSiteClient.setIdentifiers(canvas.getGameId(), canvas.getServiceId());
            MobileSiteClient.runStartupCheck();
        }

        this.resources = new ResourceArchive();
        this.retryAfterFadeOut = false;
        this.logoSoundPending = true;
        canvas.setBackground(Graphics.getColorOfRGB(0, 0, 0));
        if (!coldStart) {
            this.setState(STATE_RESTART_DELAY);
            return;
        }

        this.setState(STATE_LOAD_ARCHIVES);
        this.storedArchiveProgress = GameCanvas.readArchiveProgress();
        canvas.sceneGraph.startFade(1);

        // A phone that refuses this attribute needs the icon setting enabled.
        // Dialog 9 says so. Rough English: "Set icon information to Use."
        try {
            PhoneSystem.getAttribute(PhoneSystem.DEV_BATTERY);
        } catch (Throwable refused) {
            this.dialogNumber = ICON_SETTING_DIALOG;
            this.setState(STATE_FATAL_DIALOG);
        }
    }

    private void setState(int newState) {
        this.state = newState;
        this.stateElapsedMillis = 0;
    }

    @Override
    public final boolean update(GameCanvas canvas) {
        SceneGraph graph = canvas.sceneGraph;
        switch (this.state) {
            case STATE_LOAD_ARCHIVES:
                if (this.dialogNumber > 0) {
                    this.updateErrorDialog(canvas, graph);
                } else {
                    this.loadArchives(graph);
                }
                break;
            case STATE_LOAD_LOGO:
                if (graph.fadeState == 2 || !coldStart) {
                    this.loadLogo(graph);
                }
                break;
            case STATE_SHOW_LOGO:
                if (graph.fadeState == 0) {
                    this.updateLogo(canvas, graph);
                }
                break;
            case STATE_FATAL_DIALOG: {
                String choice = canvas.pollSystemDialog(this.dialogNumber);
                if (graph.fadeState == 0 && choice == null) {
                    IApplication.getCurrentApp().terminate();
                }
                break;
            }
            case STATE_RESTART_DELAY:
                this.restartDelayFrames++;
                if (this.restartDelayFrames > 20) {
                    this.restartDelayFrames = 0;
                    this.setState(STATE_LOAD_LOGO);
                }
                break;
            case STATE_EXIT:
                if (graph.fadeState == 2) {
                    canvas.queueScene(TitleScene.getInstance());
                }
        }

        return true;
    }

    /**
     * Poll a load error dialog. A retry fades out, closes the dialog and
     * checks the battery before loading again.
     */
    private void updateErrorDialog(GameCanvas canvas, SceneGraph graph) {
        if (this.retryAfterFadeOut) {
            if (graph.fadeState == 2) {
                canvas.closeSystemDialog();
                graph.startFade(1);
                if (PhoneSystem.getAttribute(PhoneSystem.DEV_BATTERY) == PhoneSystem.ATTR_BATTERY_PARTIAL) {
                    this.dialogNumber = LOW_BATTERY_DIALOG;
                } else {
                    this.dialogNumber = 0;
                }

                this.retryAfterFadeOut = false;
            }
            return;
        }

        // The dialog is created and polled before the fade check.
        String choice = canvas.pollSystemDialog(this.dialogNumber);
        if (graph.fadeState != 0) {
            return;
        }

        // Labels: "はい" yes, "リトライ" retry, "いいえ" no, "アプリ終了" exit app.
        if (choice == null) {
            IApplication.getCurrentApp().terminate();
        } else if (choice.equals("はい") || choice.equals("リトライ")) {
            this.retryAfterFadeOut = true;
            graph.startFade(0);
        } else if (choice.equals("いいえ") || choice.equals("アプリ終了")) {
            IApplication.getCurrentApp().terminate();
        }
    }

    /**
     * Load the indexes and common assets and record archive progress.
     *
     * A failure deletes the failed archive's files and resets the saved
     * progress to 1. It then shows the dialog whose number is the negated
     * error code.
     */
    private void loadArchives(SceneGraph graph) {
        int result = ResourceArchive.loadIndexesAndCommonAssets();
        if (result == 1) {
            graph.startFade(0);
            this.setState(STATE_LOAD_LOGO);
        } else if (result < 0) {
            ResourceArchive.deleteFailedArchiveFiles();
            GameCanvas.saveArchiveProgress(1);
            this.dialogNumber = result * -1;
            return;
        }

        int archiveIndex = ResourceArchive.getCurrentArchiveIndex();
        if (archiveIndex > this.storedArchiveProgress || archiveIndex == ResourceArchive.getArchiveRoots().length) {
            GameCanvas.saveArchiveProgress(archiveIndex);
        }
    }

    private void loadLogo(SceneGraph graph) {
        String[] names = new String[]{"bg_title0.gif", "SP_logo_001.mld"};
        if (!this.resources.load(names)) {
            this.setState(STATE_EXIT);
            return;
        }

        this.logo = ImageSprite.create(this.resources.image(names[0]));
        graph.addChildAt(this.logo, (240 - this.logo.getWidth()) / 2, 0);
        graph.startFade(1);
        this.setState(STATE_SHOW_LOGO);
        this.logo.setVisible(true);
    }

    /** Play the logo jingle once and fade out after 1500 milliseconds. */
    private void updateLogo(GameCanvas canvas, SceneGraph graph) {
        if (this.logoSoundPending) {
            AudioPlayer.play(1, this.resources.sound("SP_logo_001.mld"), 100, 0);
            this.logoSoundPending = false;
        }

        this.stateElapsedMillis = this.stateElapsedMillis + canvas.getFrameDurationMillis();
        if (this.stateElapsedMillis >= 1500) {
            graph.startFade(0);
            this.setState(STATE_EXIT);
        }
    }

    @Override
    public final void leave(GameCanvas canvas) {
        canvas.sceneGraph.removeChild(this.logo);
        this.logo = null;

        try {
            this.resources.release();
        } catch (Exception ignored) {
            // The original ignores release failures when leaving the scene.
        }

        this.resources = null;
    }
}
