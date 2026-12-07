package scene;

import c.GameCanvas;
import c.SceneGraph;

/**
 * Key handling while the storeroom grid has focus.
 *
 * It also owns the back-button animation that follows an undo or a part
 * returned to the tray. That animation locks input until its eighth update.
 */
final class StoreroomBoardInput {
    private final StoreroomScene scene;
    // Set while the room brightens and while the back button is animated.
    boolean inputLocked;
    private boolean moveCancelAnimating;
    boolean trayReturnAnimating;
    // Counts updates of the back-button press and of the hammer's shake.
    int animationFrame;

    StoreroomBoardInput(StoreroomScene scene) {
        this.scene = scene;
    }

    /** Stop the animations and unlock input for a new visit. */
    void reset() {
        inputLocked = false;
        trayReturnAnimating = false;
        moveCancelAnimating = false;
        animationFrame = 0;
    }

    /**
     * Run one update of the grid state.
     *
     * When the diary's fade out ends this hides the diary, rebuilds the
     * tray and starts the fade in. While no fade runs it handles keys and
     * refreshes the board.
     */
    void update(GameCanvas game, SceneGraph sceneGraph) {
        if (sceneGraph.fadeState == 2) {
            scene.view.hideDiary();
            scene.tray.hideParts();
            scene.tray.refreshParts(scene.resources);
            scene.tray.layoutParts();
            scene.view.updateJenniferButton(scene.isSolved());
            sceneGraph.startFade(1);
        }

        if (sceneGraph.fadeState == 0) {
            updateShownBoard(game, sceneGraph);
        }
    }

    private void updateShownBoard(GameCanvas game, SceneGraph sceneGraph) {
        StoreroomPartMoves moves = scene.partMoves;
        scene.view.updateJenniferButton(scene.isSolved());
        scene.view.setControlsVisible(moves.moveStep == 0 && moves.trayPartHeld == 0, scene.isSolved());
        boolean exitRequested = false;
        if (!inputLocked) {
            exitRequested = handleKeys(game, sceneGraph);
        }

        moves.showHeldPart(game);
        if (scene.beam.goalReached) {
            if (scene.brightenRoom()) {
                exitRequested = true;
                moves.returnHeldPartAfterSolve();
            }

            scene.applyDarkness();
        }

        scene.updateBoardDisplay();
        if (trayReturnAnimating) {
            finishTrayReturn();
        } else if (moveCancelAnimating) {
            animateBackButton();
        }

        if (exitRequested) {
            sceneGraph.startFade(0);
            scene.setState(StoreroomScene.STATE_EXIT);
        }

        scene.tray.bobArrows();
    }

    /** Handle one key press. Return true when the player leaves the room. */
    private boolean handleKeys(GameCanvas game, SceneGraph sceneGraph) {
        StoreroomPartMoves moves = scene.partMoves;
        boolean idle = moves.moveStep == 0 && moves.trayPartHeld == 0;
        if (game.wasKeyPressed(StoreroomScene.UP_KEY)) {
            pressUp();
        } else if (game.wasKeyPressed(StoreroomScene.DOWN_KEY)) {
            pressDown();
        } else if (game.wasKeyPressed(StoreroomScene.RIGHT_KEY) && !scene.cursor.jenniferButtonPressed) {
            pressSideways(1);
        } else if (game.wasKeyPressed(StoreroomScene.LEFT_KEY) && !scene.cursor.jenniferButtonPressed) {
            pressSideways(0);
        } else if (game.wasKeyPressed(StoreroomScene.RESET_KEY) && idle) {
            StoreroomScene.playSound(StoreroomScene.CONFIRM_SOUND);
            scene.resetDialog.open();
        } else if (game.wasKeyPressed(StoreroomScene.BACK_KEY) && idle) {
            StoreroomScene.playSound(StoreroomScene.CANCEL_SOUND);
            scene.cursor.setSlot(0, 0);
            scene.cursor.topBarFocused = true;
            scene.cursor.selectTopBarButton(1);
            scene.view.setBackButtonPressed(true);
            return true;
        } else if (game.wasKeyPressed(StoreroomScene.BACK_KEY) && moves.trayPartHeld == 1) {
            moves.returnTrayPart();
            trayReturnAnimating = true;
            StoreroomScene.playSound(StoreroomScene.CANCEL_SOUND);
            scene.tray.hideParts();
            scene.tray.refreshParts(scene.resources);
            scene.tray.layoutParts();
        } else if (game.wasKeyPressed(StoreroomScene.BACK_KEY) && moves.moveStep == 1) {
            moves.undoMove(game);
            moveCancelAnimating = true;
            StoreroomScene.playSound(StoreroomScene.CANCEL_SOUND);
        } else if (game.wasKeyPressed(StoreroomScene.SELECT_KEY)) {
            return pressSelect(game);
        } else if (game.wasKeyPressed(StoreroomScene.DIARY_KEY) && idle && scene.isSolved()) {
            StoreroomScene.playSound(StoreroomScene.CONFIRM_SOUND);
            scene.openDiary(sceneGraph);
        }

        return false;
    }

    /**
     * Move up. A pressed diary button is released instead of moving.
     *
     * Past the top row the top bar takes focus when no part is held.
     */
    private void pressUp() {
        StoreroomCursor cursor = scene.cursor;
        if (cursor.jenniferButtonPressed) {
            cursor.jenniferButtonPressed = false;
            StoreroomScene.playSound(StoreroomScene.CURSOR_SOUND);
        } else if (cursor.moveRow(-1)) {
            StoreroomScene.playSound(StoreroomScene.CURSOR_SOUND);
        } else if (scene.partMoves.moveStep == 0 && scene.partMoves.trayPartHeld == 0) {
            if (!cursor.topBarFocused) {
                StoreroomScene.playSound(StoreroomScene.CURSOR_SOUND);
                if (cursor.column < 2) {
                    cursor.selectTopBarButton(0);
                } else {
                    cursor.selectTopBarButton(1);
                }
            }

            cursor.topBarFocused = true;
        }
    }

    /**
     * Leave the top bar or move down. Past the bottom row this opens the
     * part tray when no part is held and the tray has parts.
     */
    private void pressDown() {
        StoreroomCursor cursor = scene.cursor;
        StoreroomPartMoves moves = scene.partMoves;
        int[] available = scene.parts.available;
        if (cursor.topBarFocused) {
            cursor.topBarFocused = false;
            StoreroomScene.playSound(StoreroomScene.CURSOR_SOUND);
        } else if (cursor.moveRow(1)) {
            StoreroomScene.playSound(StoreroomScene.CURSOR_SOUND);
        } else if (moves.moveStep == 0 && moves.trayPartHeld == 0 && scene.isSolved()) {
            // A solved room follows the same tray rule as an unsolved one.
            if (available.length != 0) {
                openTray();
            }
        } else if (moves.moveStep == 0 && moves.trayPartHeld == 0 && available.length != 0) {
            openTray();
        }
    }

    private void openTray() {
        StoreroomScene.playSound(StoreroomScene.CURSOR_SOUND);
        scene.cursor.jenniferButtonPressed = false;
        scene.setState(StoreroomScene.STATE_TRAY);
        scene.tray.startSelection(scene.cursor.column);
    }

    /**
     * Move sideways. The right key passes 1 and the left key passes 0.
     *
     * On the top bar the value selects that button. On the grid 1 moves to
     * the next slot column and 0 to the previous one.
     */
    private void pressSideways(int topBarButton) {
        StoreroomCursor cursor = scene.cursor;
        if (cursor.topBarFocused) {
            if (cursor.topBarSelection != topBarButton) {
                StoreroomScene.playSound(StoreroomScene.CURSOR_SOUND);
            }

            cursor.selectTopBarButton(topBarButton);
        } else if (cursor.moveColumn(topBarButton == 1 ? 1 : -1)) {
            StoreroomScene.playSound(StoreroomScene.CURSOR_SOUND);
        }
    }

    /**
     * Use a top-bar button or place, lift or put down a part.
     *
     * Return true when the back button was chosen.
     */
    private boolean pressSelect(GameCanvas game) {
        StoreroomCursor cursor = scene.cursor;
        StoreroomPartMoves moves = scene.partMoves;
        if (cursor.topBarFocused) {
            if (cursor.topBarSelection == 0) {
                StoreroomScene.playSound(StoreroomScene.CONFIRM_SOUND);
                scene.resetDialog.open();
            } else {
                StoreroomScene.playSound(StoreroomScene.CANCEL_SOUND);
                scene.view.setBackButtonPressed(true);
                return true;
            }
        } else if (moves.trayPartHeld == 1) {
            moves.placeTrayPart(game);
        } else {
            moves.moveStep++;
            if (moves.moveStep == 1) {
                moves.liftGridPart();
            } else if (moves.moveStep == 2) {
                moves.putDownLiftedPart(game);
            }
        }

        return false;
    }

    /**
     * Animate the back button for eight updates while input is locked.
     *
     * Return true on the update that ends the animation.
     */
    boolean animateBackButton() {
        animationFrame++;
        if (animationFrame < 8) {
            scene.cursor.selectTopBarButton(1);
            scene.view.boardCursor.setVisible(false);
            scene.view.backCursor.setVisible(true);
            scene.view.setBackButtonPressed(true);
            inputLocked = true;
            return false;
        } else {
            scene.cursor.selectTopBarButton(0);
            animationFrame = 0;
            scene.view.boardCursor.setVisible(true);
            scene.view.backCursor.setVisible(false);
            scene.view.setBackButtonPressed(false);
            moveCancelAnimating = false;
            inputLocked = false;
            return true;
        }
    }

    /**
     * Animate the back button after a tray part or the hammer goes back.
     *
     * When the animation ends the cursor moves to slot column 2 and row 2
     * and the grid state resumes. The hammer sprites stay hidden meanwhile.
     * The end also leaves hammer mode.
     */
    void finishTrayReturn() {
        StoreroomView view = scene.view;
        if (animateBackButton()) {
            scene.cursor.setSlot(2, 2);
            scene.cursor.updateArrow(view, scene.partMoves.isHoldingPart());
            view.setBackButtonPressed(false);
            scene.partMoves.trayPartHeld = 0;
            view.hammer.setVisible(false);
            view.hammerTarget.setVisible(false);
            view.hammer.setAngle(0.0F);
            view.setControlsVisible(true, scene.isSolved());
            trayReturnAnimating = false;
            scene.setState(StoreroomScene.STATE_BOARD);
        } else {
            view.hammer.setVisible(false);
            view.hammerTarget.setVisible(false);
        }
    }
}
