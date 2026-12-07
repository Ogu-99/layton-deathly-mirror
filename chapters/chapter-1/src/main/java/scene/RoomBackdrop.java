package scene;

import c.AnimatedSprite;
import c.DrawableNode;
import c.GameCanvas;
import c.GameStrings;
import c.ImageSprite;
import c.SceneGraph;
import data.RoomLayout;

/**
 * The room background and placed objects that the room scenes share.
 *
 * {@link RoomScene}, {@link RoomExitScene} and
 * {@link RoomInvestigationScene} use these helpers. Images come from the
 * room resources loaded by {@link RoomScene}. Each scene creates its own
 * sprites and detaches them when it leaves.
 */
final class RoomBackdrop {
    private RoomBackdrop() {
    }

    /** Center the room background on the 240-pixel screen and return it. */
    static ImageSprite attachBackground(GameCanvas canvas, SceneGraph sceneGraph) {
        RoomLayout room = canvas.gameState.room;
        ImageSprite background = ImageSprite.create(canvas.roomResources.image(room.getBackground()));
        if (room.isBackgroundFlipped()) {
            background.setFlipMode(1);
        } else {
            background.setFlipMode(0);
        }

        sceneGraph.addChildAt(background, (240 - background.getWidth()) / 2, 0);
        return background;
    }

    /** Return a sprite bundle name such as {@code bgoj_002.dat}. */
    static String bundleName(int number) {
        return "bgoj_".concat(GameStrings.zeroPad(number, 3)).concat(".dat");
    }

    /**
     * Attach the room's placed objects to the background and return them.
     *
     * The layout caches the first bundle it reads. A later name has no effect
     * until {@link RoomLayout#releaseSpriteBundle} runs. Callers skip this
     * method when the room has no objects. An object sprite that failed to
     * load is null here and throws a {@code NullPointerException}.
     */
    static DrawableNode[] attachObjects(GameCanvas canvas, ImageSprite background, String bundleName) {
        RoomLayout room = canvas.gameState.room;
        int objectCount = room.objectCount();
        DrawableNode[] sprites = room.createObjectSprites(canvas.roomResources, bundleName);
        for (int index = 0; index < objectCount; index++) {
            if (room.isObjectFlipped(index)) {
                ((AnimatedSprite)sprites[index]).setFlipMode(1);
            } else {
                ((AnimatedSprite)sprites[index]).setFlipMode(0);
            }

            int[] position = room.objectPosition(index);
            background.addChildAt(sprites[index], position[0], position[1]);
        }

        return sprites;
    }
}
