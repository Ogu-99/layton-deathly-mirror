package scene;

import c.GameCanvas;
import c.ImageSprite;
import c.ResourceArchive;
import c.SceneGraph;
import com.nttdocomo.ui.Image;

/**
 * The part tray below the storeroom grid and its selection state.
 *
 * The tray shows the available parts at 48-pixel spacing. Its cursor uses
 * five visible positions. Fewer than four parts are centered by a pixel
 * offset, so a part's index is cursor + scroll - offset / 48.
 */
final class StoreroomTray {
    // Indexed by part ID. Parts 1 to 4 become mirror cells 3 to 6 and part
    // 5 becomes floorboard cell 8. Part 6 is the hammer. Its entry 12 is a
    // marker and not a grid cell code.
    private static final int[] PART_CELLS = new int[]{0, 3, 4, 5, 6, 8, 12};
    private static final int HAMMER_CELL = 12;

    private final StoreroomScene scene;
    // Frame x for each visible cursor position.
    private final int[] cursorX = new int[]{0, 48, 96, 144, 192};
    private ImageSprite[] partSprites;
    private int cursorPosition;
    private int scroll;
    private int offsetPixels;
    private int arrowBob;
    private boolean arrowsMovingOut;

    StoreroomTray(StoreroomScene scene) {
        this.scene = scene;
    }

    /** Restore the selection and arrow animation for a new visit. */
    void reset() {
        arrowsMovingOut = true;
        cursorPosition = 2;
        scroll = 0;
        arrowBob = 0;
        offsetPixels = 0;
    }

    /** Create one hidden sprite for each part slot in the tray panel. */
    void buildPartSprites(ResourceArchive resources, int slotCount) {
        partSprites = new ImageSprite[slotCount];

        for (int index = 0; index < partSprites.length; index++) {
            partSprites[index] = ImageSprite.create(resources.image("p_kagami.gif"));
            partSprites[index].setVisible(false);
            scene.view.trayPanel.addChildAt(partSprites[index], 48 * index + 5, 200);
        }
    }

    /** Show every part sprite, including sprites with no part. */
    private void showParts() {
        for (int index = 0; index < partSprites.length; index++) {
            partSprites[index].setVisible(true);
        }
    }

    /** Return the cursor to the middle position and clear the scroll. */
    void centerCursor() {
        cursorPosition = 2;
        scroll = 0;
    }

    void hideParts() {
        for (int index = 0; index < partSprites.length; index++) {
            partSprites[index].setVisible(false);
        }
    }

    /** Start sliding every part one position: 0 to the right, 1 left. */
    private void scrollParts(int direction) {
        for (int index = 0; index < partSprites.length; index++) {
            if (direction == 0) {
                partSprites[index].startMove(partSprites[index].x + 48, partSprites[index].y, 5);
            } else if (direction == 1) {
                partSprites[index].startMove(partSprites[index].x - 48, partSprites[index].y, 5);
            }
        }
    }

    /**
     * Show an image for each available part and update the centering.
     *
     * Hidden sprites beyond the available parts keep their old images.
     */
    void refreshParts(ResourceArchive resources) {
        Image[] images = new Image[]{
            null,
            resources.image("p_kagami.gif"),
            resources.image("p_kagami.gif"),
            resources.image("p_kagami.gif"),
            resources.image("p_kagami.gif"),
            resources.image("p_yuka.gif"),
            resources.image("p_hammer.gif")
        };
        int[] flipModes = new int[]{0, 1, 5, 6, 0, 0, 0};
        int[] available = scene.parts.available;
        int shownCount = 0;

        for (int index = 0; index < available.length; index++) {
            if (available[index] != 0) {
                partSprites[index].setImage(images[available[index]]);
                partSprites[index].setFlipMode(flipModes[available[index]]);
                partSprites[index].setVisible(true);
                shownCount++;
            }
        }

        if (shownCount == 3 || shownCount == 2) {
            offsetPixels = 48;
        } else if (shownCount != 1 && shownCount != 0) {
            offsetPixels = 0;
        } else {
            offsetPixels = 96;
        }
    }

    /** Place every part sprite at its centered slot and update arrows. */
    void layoutParts() {
        for (int index = 0; index < partSprites.length; index++) {
            partSprites[index].x = index * 48 + 5 + offsetPixels;
        }

        updateArrows();
    }

    /** Show a scroll arrow on each side that has more parts. */
    private void updateArrows() {
        StoreroomView view = scene.view;
        if (scene.parts.available.length < 5) {
            view.trayLeftArrow.setVisible(false);
            view.trayRightArrow.setVisible(false);
        }

        if (scroll > 0) {
            view.trayLeftArrow.setVisible(true);
        } else {
            view.trayLeftArrow.setVisible(false);
        }

        if (scene.parts.available.length - (scroll + 4) > 1) {
            view.trayRightArrow.setVisible(true);
        } else {
            view.trayRightArrow.setVisible(false);
        }
    }

    /** Bob the scroll arrows from 1 pixel inward to 4 pixels outward. */
    void bobArrows() {
        scene.view.trayLeftArrow.x = 2 - arrowBob;
        scene.view.trayRightArrow.x = 230 + arrowBob;
        if (arrowsMovingOut) {
            arrowBob++;
            if (arrowBob > 3) {
                arrowsMovingOut = !arrowsMovingOut;
                return;
            }
        } else {
            arrowBob--;
            if (arrowBob < 0) {
                arrowsMovingOut = !arrowsMovingOut;
            }
        }
    }

    /** Center the cursor, clear the scroll and jump the frame there. */
    private void resetSelection() {
        cursorPosition = 2;
        scroll = 0;
        scene.view.trayFrame.setPosition(cursorX[cursorPosition], scene.view.trayFrame.y);
        scene.view.trayCursor.setVisible(false);
    }

    /**
     * Choose the tray cursor below a slot column and move the frame there.
     *
     * Positions without a part fall back to the middle position.
     */
    void startSelection(int slotColumn) {
        switch (scene.parts.available.length) {
            case 0:
            case 1:
                cursorPosition = 2;
                break;
            case 2:
                if (0 < slotColumn && slotColumn < 3) {
                    cursorPosition = slotColumn;
                } else {
                    cursorPosition = 2;
                }
                break;
            case 3:
                if (0 < slotColumn && slotColumn < 4) {
                    cursorPosition = slotColumn;
                } else {
                    cursorPosition = 2;
                }
                break;
            case 4:
                if (slotColumn < 4) {
                    cursorPosition = slotColumn;
                } else {
                    cursorPosition = 2;
                }
                break;
            case 5:
                cursorPosition = slotColumn;
                break;
            default:
                cursorPosition = slotColumn;
        }

        scene.view.trayFrame.startMove(cursorX[cursorPosition], scene.view.trayFrame.y, 1);
    }

    /** Fade back in after the diary, or handle keys while the tray shows. */
    void update(GameCanvas game, SceneGraph sceneGraph) {
        if (sceneGraph.fadeState == 2) {
            scene.view.hideDiary();
            showParts();
            scene.view.updateJenniferButton(scene.isSolved());
            sceneGraph.startFade(1);
        } else if (sceneGraph.fadeState == 0) {
            boolean exitRequested = updateSelection(game, sceneGraph);
            scene.updateBoardDisplay();
            if (exitRequested) {
                sceneGraph.startFade(0);
                scene.setState(StoreroomScene.STATE_EXIT);
            }
        }
    }

    /** Handle tray keys once the frame stops. Return true to leave. */
    private boolean updateSelection(GameCanvas game, SceneGraph sceneGraph) {
        StoreroomView view = scene.view;
        boolean exitRequested = false;
        view.trayCursor.setVisible(true);
        view.jenniferCursor.setVisible(false);
        bobArrows();
        if (view.trayFrame.advanceMove()) {
            exitRequested = handleKeys(game, sceneGraph);
        }

        for (int index = 0; index < partSprites.length; index++) {
            partSprites[index].advanceMove();
        }

        updateArrows();
        return exitRequested;
    }

    private boolean handleKeys(GameCanvas game, SceneGraph sceneGraph) {
        StoreroomView view = scene.view;
        if (game.wasKeyPressed(StoreroomScene.UP_KEY)) {
            scene.setState(StoreroomScene.STATE_BOARD);
            scene.cursor.column = cursorPosition;
            view.trayCursor.setVisible(false);
        } else if (game.wasKeyPressed(StoreroomScene.SELECT_KEY)) {
            choosePart();
        } else if (game.wasKeyPressed(StoreroomScene.RESET_KEY)) {
            StoreroomScene.playSound(StoreroomScene.CONFIRM_SOUND);
            scene.resetDialog.open();
            view.resetCursor.setVisible(true);
            view.trayCursor.setVisible(false);
        } else if (game.wasKeyPressed(StoreroomScene.BACK_KEY)) {
            StoreroomScene.playSound(StoreroomScene.CANCEL_SOUND);
            scene.cursor.setSlot(0, 0);
            scene.cursor.topBarFocused = false;
            scene.cursor.selectTopBarButton(1);
            view.setBackButtonPressed(true);
            view.backCursor.setVisible(true);
            view.trayCursor.setVisible(false);
            return true;
        } else if (game.wasKeyPressed(StoreroomScene.DIARY_KEY)) {
            if (scene.solvedState == StoreroomScene.SOLVED) {
                StoreroomScene.playSound(StoreroomScene.CONFIRM_SOUND);
                scene.openDiary(sceneGraph);
            }
        } else if (scene.parts.available.length > 0) {
            if (game.wasKeyPressed(StoreroomScene.LEFT_KEY) && 0 < selectedIndex()) {
                moveLeft();
            }

            if (game.wasKeyPressed(StoreroomScene.RIGHT_KEY) && scene.parts.available.length - 1 > selectedIndex()) {
                moveRight();
            }
        }

        return false;
    }

    private int selectedIndex() {
        return cursorPosition + scroll - offsetPixels / 48;
    }

    private void moveLeft() {
        cursorPosition--;
        if (cursorPosition < 0) {
            cursorPosition = 0;
            if (scroll > 0) {
                scrollParts(0);
                scroll--;
                if (scroll < 0) {
                    scroll = 0;
                } else {
                    StoreroomScene.playSound(StoreroomScene.CURSOR_SOUND);
                }
            }
        } else {
            StoreroomScene.playSound(StoreroomScene.CURSOR_SOUND);
        }

        refreshParts(scene.resources);
        scene.view.trayFrame.startMove(cursorX[cursorPosition], scene.view.trayFrame.y, 5);
    }

    private void moveRight() {
        int partCount = scene.parts.available.length;
        cursorPosition++;
        if (cursorPosition > 4) {
            cursorPosition = 4;
            if (partCount - 1 > cursorPosition + scroll) {
                scrollParts(1);
                scroll++;
                if (partCount < cursorPosition + scroll) {
                    scroll = partCount - cursorPosition;
                } else {
                    StoreroomScene.playSound(StoreroomScene.CURSOR_SOUND);
                }
            }
        } else {
            StoreroomScene.playSound(StoreroomScene.CURSOR_SOUND);
        }

        refreshParts(scene.resources);
        scene.view.trayFrame.startMove(cursorX[cursorPosition], scene.view.trayFrame.y, 5);
    }

    /**
     * Take the selected part, or return to the grid when the tray is empty.
     *
     * The hammer enters hammer mode. Other parts become the held part.
     */
    private void choosePart() {
        int selected = selectedIndex();
        int[] available = scene.parts.available;
        if (available.length > selected && -1 < selected) {
            scene.cursor.leaveTopBar();
            scene.setState(StoreroomScene.STATE_BOARD);
            StoreroomScene.playSound(StoreroomScene.CONFIRM_SOUND);
            int chosenCell = PART_CELLS[available[selected]];
            if (chosenCell == HAMMER_CELL) {
                scene.setState(StoreroomScene.STATE_HAMMER);
                scene.hammer.startAtCenter();
            } else {
                scene.partMoves.heldCell = chosenCell;
                scene.pieces.setHeldPartImage(scene.resources, available[selected]);
                scene.setState(StoreroomScene.STATE_BOARD);
            }

            scene.partMoves.trayPartHeld = 1;
            scene.parts.take(selected);
            scene.cursor.setSlot(2, 2);
            resetSelection();
            hideParts();
            refreshParts(scene.resources);
            layoutParts();
        } else if (available.length == 0) {
            scene.cursor.leaveTopBar();
            scene.setState(StoreroomScene.STATE_BOARD);
            StoreroomScene.playSound(StoreroomScene.CANCEL_SOUND);
        }

        for (int index = 0; index < partSprites.length; index++) {
            partSprites[index].x = index * 48 + 5 + offsetPixels;
        }

        System.gc();
        scene.view.trayCursor.setVisible(false);
    }

    /** Detach and drop the part sprites. Throws if they were never built. */
    void releasePartSprites() {
        for (int index = 0; index < partSprites.length; index++) {
            if (partSprites[index] != null) {
                partSprites[index].detach();
                partSprites[index] = null;
            }
        }
    }
}
