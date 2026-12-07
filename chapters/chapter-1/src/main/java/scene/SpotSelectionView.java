package scene;

import c.GameCanvas;
import c.ImageSprite;

/**
 * The selection indicators of the investigation scene.
 *
 * A magnifying glass marks the selected spot. The Return spot is shown as a
 * back button in the lower-right corner with a highlight and a pointing
 * cursor. {@link RoomInvestigationScene} recreates the sprites on every
 * entry. The cursor animation continues across entries.
 */
final class SpotSelectionView {
    private ImageSprite spotCursor;
    private ImageSprite backLabel;
    private ImageSprite backHighlight;
    private ImageSprite backCursor;
    private int backCursorX;
    private int backCursorY;
    private int backCursorFrame = 0;
    private boolean hasReturnSpot = false;

    /**
     * Create the back button and the spot cursor on the room background.
     *
     * Without spots the back button starts highlighted and the spot cursor
     * stays detached.
     */
    void create(ImageSprite background, int[][] spotPositions, int spotCount, int selectedSpot) {
        createBackButton(background);
        spotCursor = ImageSprite.create(GameCanvas.commonResources.image("i_main30.gif"));
        if (spotCount > 0) {
            background.addChildAt(spotCursor, spotPositions[selectedSpot][0], spotPositions[selectedSpot][1]);
            backHighlight.setVisible(false);
        } else {
            backHighlight.setVisible(true);
            backCursor.setVisible(true);
        }
    }

    private void createBackButton(ImageSprite background) {
        // The left half of i_back.gif is the label "2.もどる" (2: back).
        // The right half is its highlight, drawn behind the label.
        backLabel = ImageSprite.create(GameCanvas.commonResources.image("i_back.gif"));
        backLabel.setSourceRegion(0, 0, 40, 15);
        backHighlight = ImageSprite.create(GameCanvas.commonResources.image("i_back.gif"));
        backHighlight.setSourceRegion(40, 0, 40, 15);
        int buttonX = background.getWidth() - backLabel.getWidth() - 22;
        int buttonY = background.getHeight() - backLabel.getHeight() - 9;
        background.addChildAt(backHighlight, buttonX, buttonY);
        background.addChildAt(backLabel, buttonX, buttonY);
        backCursor = ImageSprite.create(GameCanvas.commonResources.image("i_cur.gif"));
        backCursor.setFlipMode(5);
        backCursor.setVisible(false);
        backCursorX = buttonX - 17;
        backCursorY = buttonY + 2;
        background.addChildAt(backCursor, backCursorX, backCursorY);
    }

    /** Record whether the room has a Return spot. Hide the button if not. */
    void setHasReturnSpot(boolean hasReturnSpot) {
        this.hasReturnSpot = hasReturnSpot;
        if (!hasReturnSpot) {
            backHighlight.setVisible(false);
            backLabel.setVisible(false);
            backCursor.setVisible(false);
        }
    }

    /** Show or hide the spot cursor and the back label of a Return spot. */
    void setVisible(boolean visible) {
        spotCursor.setVisible(visible);
        if (hasReturnSpot) {
            backLabel.setVisible(visible);
        }
    }

    /** Highlight the back button and hide the spot cursor. */
    void selectBackButton() {
        spotCursor.setVisible(false);
        backCursor.setVisible(true);
        backHighlight.setVisible(true);
    }

    /** Move the spot cursor to an [x, y] spot position and show it. */
    void selectSpot(int[] position) {
        spotCursor.setPosition(position[0], position[1]);
        spotCursor.setVisible(true);
        backCursor.setVisible(false);
        backHighlight.setVisible(false);
    }

    /** Advance the back cursor animation by one frame, visible or not. */
    void animateBackCursor() {
        GameCanvas.animateCursor(backCursor, backCursorX, backCursorY, backCursorFrame);
        backCursorFrame++;
    }

    /** Shift the back button two pixels down and right to show a press. */
    void pressBackButton() {
        backLabel.setPosition(backLabel.x + 2, backLabel.y + 2);
        backHighlight.setPosition(backHighlight.x + 2, backHighlight.y + 2);
    }

    /** Detach and drop the spot cursor and the back button. */
    void detach(ImageSprite background) {
        background.removeChild(spotCursor);
        spotCursor = null;
        background.removeChild(backLabel);
        backLabel = null;
        background.removeChild(backHighlight);
        backHighlight = null;
        background.removeChild(backCursor);
        backCursor = null;
    }
}
