package scene;

import c.GameCanvas;
import c.SceneGraph;
import c.VibrationController;

/**
 * Hammer mode, where the player chooses a wall between slots to break.
 *
 * The target is a grid cell between slots. Odd rows use even columns
 * (vertical walls) and even rows use odd columns (horizontal walls).
 * Vertical moves zigzag between the two kinds of target. The two edge
 * flags keep that zigzag at the left boundary after the hammer reaches it.
 */
final class StoreroomHammer {
    private final StoreroomScene scene;
    private int column;
    private int row;
    // Set when moving left clamps at column 0. Vertical zigzags then go left.
    private int zigzagLeft;
    // Set when a vertical move clamps at column 1. The next one goes to 0.
    // A new visit does not clear it.
    private int leftEdgeClamped;
    private boolean striking;
    private int targetWall;
    private int blinkingWall;
    private int blinkFrame;

    StoreroomHammer(StoreroomScene scene) {
        this.scene = scene;
    }

    /** Restore the target and stop a strike for a new visit. */
    void reset() {
        striking = false;
        column = 1;
        row = 1;
        zigzagLeft = 0;
    }

    /** Target the horizontal wall at grid row 4 and column 5. */
    void startAtCenter() {
        column = 5;
        row = 4;
    }

    /**
     * Run one update of hammer mode.
     *
     * Keys are ignored during a strike shake, a back-button animation and
     * the brightening after the light reaches the bulb.
     */
    void update(GameCanvas game, SceneGraph sceneGraph) {
        StoreroomView view = scene.view;
        StoreroomBoardInput input = scene.input;
        view.setControlsVisible(false, scene.isSolved());
        view.hammer.setPosition(column * 19 + 19, row * 19 + 3);
        view.hammer.setVisible(true);
        view.hammerTarget.setVisible(true);
        scene.cursor.setSlot(column / 2, row / 2);
        if (input.animationFrame == 0 && !input.inputLocked) {
            handleKeys(game);
            placeTargetHighlight();
            blinkTargetWall(column, row, true);
        }

        boolean exitRequested = false;
        if (scene.beam.goalReached) {
            if (scene.brightenRoom()) {
                exitRequested = true;
                scene.partMoves.moveStep = 0;
                scene.parts.returnToSlot(StoreroomParts.PART_HAMMER);
            }

            scene.applyDarkness();
        }

        if (striking) {
            view.hammer.setPivot(view.hammer.getWidth() / 2, view.hammer.getHeight() / 2);
            view.hammer.setAngle(315.0F);
            striking = updateStrikeShake(game);
            scene.cursor.topBarFocused = false;
        }

        scene.updateBoardDisplay();
        if (input.trayReturnAnimating) {
            input.finishTrayReturn();
            blinkTargetWall(column, row, false);
        } else {
            view.boardCursor.setVisible(true);
            view.boardCursor.setPosition(view.hammer.x, view.hammer.y - 10);
        }

        if (exitRequested) {
            sceneGraph.startFade(0);
            scene.setState(StoreroomScene.STATE_EXIT);
        }

        scene.tray.bobArrows();
        scene.tray.hideParts();
        scene.tray.refreshParts(scene.resources);
        scene.tray.layoutParts();
    }

    private void handleKeys(GameCanvas game) {
        if (game.wasKeyPressed(StoreroomScene.UP_KEY)) {
            moveUp();
        } else if (game.wasKeyPressed(StoreroomScene.DOWN_KEY)) {
            moveDown();
        } else if (game.wasKeyPressed(StoreroomScene.LEFT_KEY)) {
            moveLeft();
        } else if (game.wasKeyPressed(StoreroomScene.RIGHT_KEY)) {
            moveRight();
        } else if (game.wasKeyPressed(StoreroomScene.SELECT_KEY)) {
            strikeTarget(game);
        } else if (game.wasKeyPressed(StoreroomScene.BACK_KEY) && !striking) {
            scene.parts.append(StoreroomParts.PART_HAMMER);
            StoreroomScene.playSound(StoreroomScene.CANCEL_SOUND);
            scene.input.trayReturnAnimating = true;
        }
    }

    private void moveUp() {
        row += -1;
        if (row < 1) {
            row = 1;
            return;
        }

        StoreroomScene.playSound(StoreroomScene.CURSOR_SOUND);
        if (row % 2 == 0) {
            column--;
            if (column < 1) {
                column = 1;
                leftEdgeClamped = 1;
            }
        } else {
            zigzagToOddRow();
        }
    }

    private void moveDown() {
        row++;
        if (row > 7) {
            row = 7;
            return;
        }

        StoreroomScene.playSound(StoreroomScene.CURSOR_SOUND);
        if (row % 2 == 0) {
            column--;
            // Moving up clamps below 1, but moving down clamps below 0. Both
            // give the same result while odd rows hold even columns.
            if (column < 0) {
                column = 1;
                leftEdgeClamped = 1;
            }
        } else {
            zigzagToOddRow();
        }
    }

    /** Choose the column after a vertical move onto an odd row. */
    private void zigzagToOddRow() {
        if (column == 1 && leftEdgeClamped == 1) {
            column--;
            leftEdgeClamped = 0;
        } else {
            column++;
            if (column > 10) {
                column = 10;
            }

            if (zigzagLeft == 1) {
                column -= 2;
            }
        }
    }

    private void moveLeft() {
        column += -2;
        if (row % 2 == 0) {
            if (column < 1) {
                column = 1;
            } else {
                StoreroomScene.playSound(StoreroomScene.CURSOR_SOUND);
            }
        } else if (column < 0) {
            column = 0;
            zigzagLeft = 1;
        } else {
            StoreroomScene.playSound(StoreroomScene.CURSOR_SOUND);
        }
    }

    private void moveRight() {
        leftEdgeClamped = 0;
        zigzagLeft = 0;
        column += 2;
        if (row % 2 == 0) {
            if (column > 9) {
                column = 9;
            } else {
                StoreroomScene.playSound(StoreroomScene.CURSOR_SOUND);
            }
        } else if (column > 10) {
            column = 10;
        } else {
            StoreroomScene.playSound(StoreroomScene.CURSOR_SOUND);
        }
    }

    /**
     * Break the target wall and use up the hammer part.
     *
     * Nothing happens unless the target cell holds a wall.
     */
    private void strikeTarget(GameCanvas game) {
        if (!scene.board.cellIs(StoreroomBoard.CELL_WALL, row, column)) {
            return;
        }

        StoreroomPieces pieces = scene.pieces;
        for (int index = 0; index < pieces.walls.length; index++) {
            pieces.walls[index].setVisible(false);
        }

        striking = true;
        VibrationController.start(3);
        scene.board.cells[row][column] = 0;
        blinkingWall = -1;
        blinkFrame = 0;
        pieces.refresh(game);
        scene.partMoves.trayPartHeld = 0;
        StoreroomScene.playSound(StoreroomScene.CONFIRM_SOUND);
    }

    /** Outline the target: tall for a vertical wall, wide for a horizontal. */
    private void placeTargetHighlight() {
        StoreroomView view = scene.view;
        if (column % 2 == 0) {
            view.hammerTarget.setPosition(column * 19 + 22, row * 19);
            view.hammerTarget.setSize(8, 34);
        } else {
            view.hammerTarget.setPosition(column * 19 + 8, row * 19 + 14);
            view.hammerTarget.setSize(34, 8);
        }
    }

    /**
     * Blink the wall under the target. Show the previous target's wall
     * again when the target changes.
     *
     * In each cycle of twenty calls the wall is visible for nine and hidden
     * for eleven while {@code blinking} is true. With {@code blinking}
     * false the wall stays visible.
     */
    private void blinkTargetWall(int targetColumn, int targetRow, boolean blinking) {
        StoreroomPieces pieces = scene.pieces;
        targetWall = scene.board.wallOrdinalAt(targetColumn, targetRow);
        if (targetWall >= 0) {
            blinkFrame++;
            if (blinkFrame < 10) {
                pieces.walls[targetWall].setVisible(true);
            } else if (blinkFrame < 20) {
                pieces.walls[targetWall].setVisible(false);
            } else {
                blinkFrame = 0;
            }

            if (!blinking) {
                pieces.walls[targetWall].setVisible(true);
            }

            if (blinkingWall != targetWall) {
                if (blinkingWall >= 0) {
                    pieces.walls[blinkingWall].setVisible(true);
                }

                blinkingWall = targetWall;
                blinkFrame = 0;
                if (!blinking) {
                    pieces.walls[blinkingWall].setVisible(true);
                    return;
                }
            }
        } else {
            if (blinkingWall >= 0) {
                pieces.walls[blinkingWall].setVisible(true);
            }

            blinkingWall = -1;
            blinkFrame = 0;
        }
    }

    /**
     * Shake the scene graph after a strike. Return false when it ends.
     *
     * The graph moves one pixel down and right on odd updates. The eighth
     * update puts the graph back and returns to the grid state.
     */
    private boolean updateStrikeShake(GameCanvas game) {
        StoreroomView view = scene.view;
        StoreroomBoardInput input = scene.input;
        boolean shaking = true;
        input.animationFrame++;
        if (input.animationFrame < 8) {
            view.boardCursor.setVisible(false);
            game.sceneGraph.setPosition(0 + input.animationFrame % 2, 0 + input.animationFrame % 2);
        } else {
            game.sceneGraph.setPosition(0, 0);
            input.animationFrame = 0;
            shaking = false;
            scene.setState(StoreroomScene.STATE_BOARD);
            scene.cursor.updateArrow(view, scene.partMoves.isHoldingPart());
            view.hammer.setVisible(false);
            view.hammerTarget.setVisible(false);
            view.hammer.setAngle(0.0F);
            view.boardCursor.setVisible(true);
            view.setControlsVisible(true, scene.isSolved());
        }

        return shaking;
    }
}
