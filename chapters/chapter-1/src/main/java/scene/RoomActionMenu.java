package scene;

import c.GameCanvas;
import c.ImageSprite;

/**
 * The investigate, move, bag and map icons along the bottom of a room.
 *
 * Each action has a normal, a selected and a pressed icon and a numbered
 * label. The menu lives as long as {@link RoomScene}. Its sprites are
 * recreated on every room entry. The cursor animation continues across
 * entries.
 */
final class RoomActionMenu {
    static final int ACTION_INVESTIGATE = 0;
    static final int ACTION_MOVE = 1;
    static final int ACTION_BAG = 2;
    static final int ACTION_MAP = 3;

    private static final int ACTION_COUNT = 4;
    private static final int ICONS_PER_ACTION = 3;
    private static final int ICON_SELECTED = 1;
    private static final int ICON_PRESSED = 2;
    // The four action labels follow the twelve icons.
    private static final int FIRST_LABEL = ACTION_COUNT * ICONS_PER_ACTION;

    // Normal, selected and pressed icons for each action, then the labels.
    // The labels read "1.ちょうさ", "2.いどう", "3.かばん" and
    // "4.ちず" (1 investigate, 2 move, 3 bag, 4 map).
    private static final String[] IMAGE_NAMES = new String[]{
        "i_main30.gif",
        "i_main31.gif",
        "i_main32.gif",
        "i_main40.gif",
        "i_main41.gif",
        "i_main42.gif",
        "i_main20.gif",
        "i_main21.gif",
        "i_main22.gif",
        "i_main10.gif",
        "i_main11.gif",
        "i_main12.gif",
        "t_main30.gif",
        "t_main40.gif",
        "t_main20.gif",
        "t_main10.gif"
    };

    private final ImageSprite[] sprites = new ImageSprite[IMAGE_NAMES.length];
    private ImageSprite cursor;
    private int cursorFrame = 0;

    /** Create the icons, labels and cursor without attaching them. */
    void createSprites() {
        for (int index = 0; index < IMAGE_NAMES.length; index++) {
            sprites[index] = ImageSprite.create(GameCanvas.commonResources.image(IMAGE_NAMES[index]));
        }

        cursor = ImageSprite.create(GameCanvas.commonResources.image("i_cur.gif"));
    }

    /**
     * Lay out the menu on the room background.
     *
     * Without exits the move icons and label stay detached. The move icons
     * still receive a position.
     */
    void attach(ImageSprite background, boolean moveAvailable) {
        for (int index = 0; index < FIRST_LABEL; index++) {
            boolean moveIcon = index >= ACTION_MOVE * ICONS_PER_ACTION && index < ACTION_BAG * ICONS_PER_ACTION;
            if (moveAvailable || !moveIcon) {
                background.addChild(sprites[index]);
            }

            if (index % ICONS_PER_ACTION != 0) {
                sprites[index].setVisible(false);
            }

            int action = index / ICONS_PER_ACTION;
            sprites[index].setPosition(27 + action * 54, 196);
        }

        background.addChildAt(sprites[FIRST_LABEL + ACTION_INVESTIGATE], 21, 226);
        if (moveAvailable) {
            background.addChildAt(sprites[FIRST_LABEL + ACTION_MOVE], 78, 226);
        }

        background.addChildAt(sprites[FIRST_LABEL + ACTION_BAG], 130, 226);
        background.addChildAt(sprites[FIRST_LABEL + ACTION_MAP], 188, 226);
        background.addChild(cursor);

        // Only the first icon receives a centered pivot.
        sprites[0].setPivot(sprites[0].getWidth() / 2, sprites[0].getHeight() / 2);
    }

    /**
     * Show the action's selected or pressed icon and move the cursor to it.
     *
     * Each call also advances the cursor animation by one frame.
     */
    void highlight(int selectedAction, boolean pressed) {
        for (int action = 0; action < ACTION_COUNT; action++) {
            sprites[action * ICONS_PER_ACTION].setVisible(true);
            sprites[action * ICONS_PER_ACTION + ICON_SELECTED].setVisible(false);
            sprites[action * ICONS_PER_ACTION + ICON_PRESSED].setVisible(false);
        }

        int firstIcon = selectedAction * ICONS_PER_ACTION;
        sprites[firstIcon].setVisible(false);
        if (pressed) {
            sprites[firstIcon + ICON_PRESSED].setVisible(true);
        } else {
            sprites[firstIcon + ICON_SELECTED].setVisible(true);
        }

        int cursorX = sprites[firstIcon + ICON_SELECTED].x - 12;
        int cursorY = sprites[firstIcon + ICON_SELECTED].y + 8;
        cursor.setFlipMode(5);
        cursor.setPosition(cursorX, cursorY);
        GameCanvas.animateCursor(cursor, cursorX, cursorY, cursorFrame);
        cursorFrame++;
    }

    /** Show or hide the normal and selected icons, labels and cursor. */
    void setVisible(boolean visible) {
        for (int action = 0; action < ACTION_COUNT; action++) {
            sprites[action * ICONS_PER_ACTION].setVisible(visible);
            sprites[action * ICONS_PER_ACTION + ICON_SELECTED].setVisible(visible);
            sprites[FIRST_LABEL + action].setVisible(visible);
        }

        cursor.setVisible(visible);
    }

    /** Detach and drop the icons and labels. The cursor stays attached. */
    void detachIcons(ImageSprite background) {
        for (int index = 0; index < sprites.length; index++) {
            background.removeChild(sprites[index]);
            sprites[index] = null;
        }
    }

    void detachCursor(ImageSprite background) {
        background.removeChild(cursor);
        cursor = null;
    }
}
