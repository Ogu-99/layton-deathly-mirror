package scene;

import c.AudioPlayer;
import c.GameCanvas;
import c.GameScene;
import c.ResourceArchive;
import c.SceneGraph;
import c.VibrationController;
import com.nttdocomo.ui.Graphics;
import com.nttdocomo.ui.IApplication;
import data.GameSettings;

/**
 * Volume and vibration options with Back and Exit App buttons.
 *
 * Changes apply and save at once. Back returns to the scene passed to
 * {@link #prepare}. Exit App asks for confirmation and terminates the
 * application.
 */
public final class OptionsScene implements GameScene {
    private static final int STATE_WAIT_FOR_FADE_IN = 0;
    private static final int STATE_MENU = 1;
    private static final int STATE_EXIT_DIALOG = 2;
    private static final int STATE_EXIT_CONFIRMED = 3;
    private static final int STATE_EXIT_RESULT = 4;
    private static final int STATE_LEAVE = 99;

    private static final int ROW_SOUND = OptionsPanel.ROW_SOUND;
    private static final int ROW_VIBRATION = OptionsPanel.ROW_VIBRATION;
    private static final int ROW_BUTTONS = OptionsPanel.ROW_BUTTONS;
    private static final int COLUMN_EXIT = OptionsPanel.COLUMN_EXIT;
    private static final int COLUMN_BACK = OptionsPanel.COLUMN_BACK;

    private static final OptionsScene INSTANCE = new OptionsScene();
    private static GameScene returnScene;
    private int state;
    // Null when the resources failed to load or the scene has left. The
    // update method does not check it.
    private OptionsPanel panel;
    private int volumeLevel;
    private boolean vibrationEnabled;
    private int selectedRow;
    // Column of the bottom row. Up and Down do nothing while it is Exit.
    private int bottomColumn;
    private ResourceArchive resources;

    private OptionsScene() {
    }

    /** Return the shared scene. Back later returns to the given scene. */
    public static OptionsScene prepare(GameScene previousScene) {
        returnScene = previousScene;
        return INSTANCE;
    }

    @Override
    public final void enter(GameCanvas canvas) {
        SceneGraph graph = canvas.sceneGraph;
        this.resources = new ResourceArchive();
        canvas.setBackground(Graphics.getColorOfRGB(0, 0, 0));
        this.selectedRow = ROW_SOUND;
        this.bottomColumn = COLUMN_BACK;
        this.volumeLevel = AudioPlayer.getVolumeLevel();
        this.vibrationEnabled = VibrationController.enabled;
        GameSettings.saveSetting(1);
        this.state = STATE_WAIT_FOR_FADE_IN;
        String[] names = new String[]{
            "bg_hanyou.jpg",
            "bg_option0.gif",
            "i_option0.gif",
            "i_option1.gif",
            "i_option2.gif",
            "i_option3.gif",
            "i_option4.gif",
            "i_option4.gif",
            "i_end.gif"
        };
        if (!this.resources.load(names)) {
            this.state = STATE_LEAVE;
            return;
        }

        this.panel = new OptionsPanel(this.resources, names);
        this.panel.attach(graph);
        this.panel.showVolume(this.volumeLevel);
        this.panel.showVibration(this.vibrationEnabled);
        this.panel.showSelection(this.selectedRow, this.bottomColumn);
        graph.startFade(1);
        canvas.method_350(0);
    }

    @Override
    public final boolean update(GameCanvas canvas) {
        SceneGraph graph = canvas.sceneGraph;
        // The mute key can change the volume while this scene is open.
        this.volumeLevel = AudioPlayer.getVolumeLevel();
        this.panel.showVolume(this.volumeLevel);
        this.panel.showVibration(this.vibrationEnabled);
        this.panel.showSelection(this.selectedRow, this.bottomColumn);
        switch (this.state) {
            case STATE_WAIT_FOR_FADE_IN:
                if (graph.fadeState == 0) {
                    this.state = STATE_MENU;
                }
                break;
            case STATE_MENU:
                this.updateMenu(canvas, graph);
                break;
            case STATE_EXIT_DIALOG:
                if (this.panel.exitDialog.update(canvas)) {
                    this.state = STATE_EXIT_CONFIRMED;
                }
                break;
            case STATE_EXIT_CONFIRMED: {
                this.state = STATE_EXIT_RESULT;
                String sound = this.panel.exitDialog.confirmationSound();
                AudioPlayer.play(1, GameCanvas.commonResources.sound(sound), 100, 0);
                break;
            }
            case STATE_EXIT_RESULT:
                this.finishExitDialog();
                break;
            case STATE_LEAVE:
                if (graph.fadeState == 2) {
                    canvas.queueScene(returnScene);
                }
        }

        return true;
    }

    /**
     * Handle one key per update in priority order: Up, Down, Left, Right,
     * Select, 1 and 2. Keys 1 and 2 are shortcuts for Exit App and Back.
     */
    private void updateMenu(GameCanvas canvas, SceneGraph graph) {
        if (canvas.wasKeyPressed(131072)) {
            this.moveRow(-1);
        } else if (canvas.wasKeyPressed(524288)) {
            this.moveRow(1);
        } else if (canvas.wasKeyPressed(65536)) {
            if (this.bottomColumn == COLUMN_BACK) {
                playCursorSound();
            }

            this.changeSelectedOption(false);
        } else if (canvas.wasKeyPressed(262144)) {
            if (this.selectedRow != ROW_BUTTONS || this.bottomColumn == COLUMN_EXIT) {
                playCursorSound();
            }

            this.changeSelectedOption(true);
        } else if (canvas.wasKeyPressed(1048576)) {
            if (this.selectedRow == ROW_BUTTONS) {
                if (this.bottomColumn == COLUMN_BACK) {
                    this.returnToPreviousScene(graph);
                } else {
                    this.openExitDialog();
                }
            }
        } else if (canvas.wasKeyPressed(2)) {
            this.openExitDialog();
        } else if (canvas.wasKeyPressed(4)) {
            this.returnToPreviousScene(graph);
        }
    }

    static void playCursorSound() {
        AudioPlayer.play(1, GameCanvas.commonResources.sound("se_018.mld"), 100, 0);
    }

    /** Move between rows. The bottom row's Exit column blocks movement. */
    private void moveRow(int step) {
        if (this.bottomColumn != COLUMN_BACK) {
            return;
        }

        this.selectedRow += step;
        if (this.selectedRow < ROW_SOUND) {
            this.selectedRow = ROW_SOUND;
        } else if (this.selectedRow > ROW_BUTTONS) {
            this.selectedRow = ROW_BUTTONS;
        } else {
            playCursorSound();
        }
    }

    /**
     * Change the selected row's option with Left or Right.
     *
     * Volume cycles through levels 0 to 3. Either key toggles vibration and
     * a new On setting vibrates briefly. In the bottom row Left selects
     * Exit App and Right selects Back.
     */
    private void changeSelectedOption(boolean right) {
        if (this.selectedRow == ROW_SOUND) {
            if (right) {
                this.volumeLevel++;
                if (this.volumeLevel > 3) {
                    this.volumeLevel = 0;
                }
            } else {
                this.volumeLevel--;
                if (this.volumeLevel < 0) {
                    this.volumeLevel = 3;
                }
            }

            this.applyVolumeLevel();
        } else if (this.selectedRow == ROW_VIBRATION) {
            this.vibrationEnabled = !this.vibrationEnabled;
            if (this.vibrationEnabled) {
                VibrationController.start(5);
            }

            VibrationController.enabled = this.vibrationEnabled;
            GameSettings.saveSetting(1);
        } else if (this.selectedRow == ROW_BUTTONS) {
            this.bottomColumn = right ? COLUMN_BACK : COLUMN_EXIT;
        }
    }

    /** Apply and save the level. A nonzero level is also the unmute level. */
    private void applyVolumeLevel() {
        AudioPlayer.setVolumeLevel(this.volumeLevel);
        GameSettings.saveSetting(0);
        if (this.volumeLevel != 0) {
            GameSettings.saveUnmutedVolume(this.volumeLevel);
        }
    }

    /**
     * Exit after Yes or close the dialog after No.
     *
     * Yes waits while channel 1 reports media event 1, the playing event.
     * The last event is -1 right after a play request. The application can
     * therefore terminate before the sound is heard.
     */
    private void finishExitDialog() {
        if (this.panel.exitDialog.choice() == ExitConfirmation.CHOICE_YES) {
            if (AudioPlayer.getLastMediaEvent(1) != 1) {
                IApplication.getCurrentApp().terminate();
            }
            return;
        }

        this.panel.closeExitDialog();
        this.state = STATE_MENU;
    }

    /** Press Back and fade out to the scene that opened the options. */
    private void returnToPreviousScene(SceneGraph graph) {
        this.selectedRow = ROW_BUTTONS;
        this.bottomColumn = COLUMN_BACK;
        this.panel.showSelection(this.selectedRow, this.bottomColumn);
        this.panel.pressBack();
        AudioPlayer.play(1, GameCanvas.commonResources.sound("se_004.mld"), 100, 0);
        this.state = STATE_LEAVE;
        graph.startFade(0);
    }

    /** Press Exit App and show the confirmation with No selected. */
    private void openExitDialog() {
        this.selectedRow = ROW_BUTTONS;
        this.bottomColumn = COLUMN_EXIT;
        this.panel.showSelection(this.selectedRow, this.bottomColumn);
        this.panel.openExitDialog();
        AudioPlayer.play(1, GameCanvas.commonResources.sound("se_011.mld"), 100, 0);
        this.state = STATE_EXIT_DIALOG;
    }

    @Override
    public final void leave(GameCanvas canvas) {
        if (this.panel != null) {
            this.panel.detach(canvas.sceneGraph);
        }

        this.panel = null;

        try {
            this.resources.release();
        } catch (Exception ignored) {
            // The original ignores release failures when leaving the scene.
        }

        this.resources = null;
    }
}
