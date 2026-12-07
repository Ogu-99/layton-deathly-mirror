package scene;

import c.GameCanvas;

/**
 * The storeroom's reset confirmation and the reset it performs.
 *
 * Button 0 is yes and button 1 is no. A confirmed choice shows its pressed
 * button until the dialog closes on the tenth update after Select.
 */
final class StoreroomResetDialog {
    private final StoreroomScene scene;
    // 0 is yes and 1 is no.
    private int selection;
    private int closeFrame;
    // One after Select until the dialog closes.
    private int confirmed;

    StoreroomResetDialog(StoreroomScene scene) {
        this.scene = scene;
    }

    /** Focus no and clear a pending confirmation for a new visit. */
    void reset() {
        closeFrame = 0;
        confirmed = 0;
        selection = 1;
    }

    /** Focus the reset button and show the dialog. */
    void open() {
        scene.cursor.topBarFocused = true;
        scene.cursor.selectTopBarButton(0);
        scene.cursor.setSlot(0, 0);
        scene.view.setResetButtonPressed(true);
        scene.view.resetNodes[StoreroomView.DIALOG_OVERLAY].setVisible(true);
        scene.setState(StoreroomScene.STATE_RESET_DIALOG);
    }

    /** Handle the dialog keys. Close it ten updates after Select. */
    void update(GameCanvas game) {
        if (confirmed == 0) {
            if (game.wasKeyPressed(StoreroomScene.LEFT_KEY)) {
                if (selection != 0) {
                    StoreroomScene.playSound(StoreroomScene.CURSOR_SOUND);
                }

                selection = 0;
                scene.view.selectDialogButton(selection);
            } else if (game.wasKeyPressed(StoreroomScene.RIGHT_KEY)) {
                if (selection != 1) {
                    StoreroomScene.playSound(StoreroomScene.CURSOR_SOUND);
                }

                selection = 1;
                scene.view.selectDialogButton(selection);
            } else if (game.wasKeyPressed(StoreroomScene.SELECT_KEY)) {
                confirmed = 1;
                if (selection == 0) {
                    StoreroomScene.playSound(StoreroomScene.CONFIRM_SOUND);
                    scene.view.setDialogButtonPressed(0, true);
                    scene.view.litLamp.setVisible(false);
                } else {
                    StoreroomScene.playSound(StoreroomScene.CANCEL_SOUND);
                    scene.view.setDialogButtonPressed(1, true);
                }
            }
        }

        if (confirmed == 1) {
            // The Select update counts as frame 1. Frame 11 closes the
            // dialog.
            closeFrame++;
            if (closeFrame > 10) {
                close(game);
            }
        }
    }

    private void close(GameCanvas game) {
        scene.view.resetNodes[StoreroomView.DIALOG_OVERLAY].setVisible(false);
        scene.setState(StoreroomScene.STATE_BOARD);
        scene.view.setResetButtonPressed(false);
        confirmed = 0;
        closeFrame = 0;
        if (selection == 0) {
            resetRoom(game);
        }

        selection = 1;
        scene.view.setDialogButtonPressed(0, false);
        scene.view.setDialogButtonPressed(1, false);
        scene.view.selectDialogButton(selection);
    }

    /**
     * Restore the map file's grid and every collected part.
     *
     * Broken walls return and used parts such as the hammer come back.
     * The recorded floorboard cells are cleared.
     */
    private void resetRoom(GameCanvas game) {
        game.saveData.getStoreroom().restoreCollectedParts();
        game.saveData.getStoreroom().clearFloorboardCells();
        scene.pieces.hideFloorboards();
        scene.parts.load(game.saveData);
        scene.board.load(game, scene.board.mapText, false, scene.beam);
        scene.board.useLayout(game.saveData);
        scene.pieces.refresh(game);
        scene.beam.restart();
        scene.tray.centerCursor();
        scene.tray.hideParts();
        scene.tray.refreshParts(scene.resources);
        scene.tray.layoutParts();
    }
}
