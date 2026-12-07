package scene;

import c.AnimatedSprite;
import c.DrawableNode;

/**
 * Shake effects from the Shake, ShakeBG, ShakeSP and ShakeALL commands.
 *
 * Each update moves the shaken nodes one pixel diagonally and alternates
 * the direction. The background and a single sprite move in opposite
 * directions. ShakeALL moves only the characters. The update numbered
 * frame count plus one ends the effect and puts the nodes back at their
 * saved positions.
 *
 * The direction phase is never reset. The next shake therefore starts in
 * the direction where the previous one stopped.
 */
final class EventShake {
    private boolean phase = true;
    private int elapsedFrames = 0;
    private int durationFrames = 0;
    private boolean shakingBackground = false;
    private int backgroundX = 0;
    private int backgroundY = 0;
    private boolean shakingSprite = false;
    private int spriteX = 0;
    private int spriteY = 0;
    private int[] allX;
    private int[] allY;

    /**
     * Start shaking the background and one character. A missing character
     * leaves only the background shaking.
     */
    void startShake(DrawableNode background, EventSprites sprites, int characterId, int frames) {
        this.saveBackground(background);
        this.saveSprite(sprites, characterId);
        this.durationFrames = frames;
    }

    /** Start shaking only the background. */
    void startBackgroundShake(DrawableNode background, int frames) {
        this.saveBackground(background);
        this.durationFrames = frames;
    }

    /** Start shaking one character. A missing character makes it a pause. */
    void startSpriteShake(EventSprites sprites, int characterId, int frames) {
        this.saveSprite(sprites, characterId);
        this.durationFrames = frames;
    }

    private void saveBackground(DrawableNode background) {
        this.backgroundX = background.x;
        this.backgroundY = background.y;
        this.shakingBackground = true;
    }

    private void saveSprite(EventSprites sprites, int characterId) {
        int slot = sprites.find(characterId);
        if (slot >= 0) {
            this.spriteX = sprites.get(slot).x;
            this.spriteY = sprites.get(slot).y;
            this.shakingSprite = true;
        }
    }

    /**
     * Advance a single shake. Return true on the update that ends it.
     *
     * The character slot is looked up again on every update. A failure is
     * ignored and the method returns false. The shake then stays active.
     */
    boolean update(DrawableNode background, EventSprites sprites, int characterId) {
        try {
            int slot = sprites.find(characterId);
            int offset = this.phase ? 1 : -1;
            if (this.shakingBackground) {
                background.setPosition(this.backgroundX - offset, this.backgroundY - offset);
            }

            if (this.shakingSprite) {
                sprites.get(slot).setPosition(this.spriteX + offset, this.spriteY + offset);
            }

            this.phase = !this.phase;
            this.elapsedFrames++;
            if (this.elapsedFrames <= this.durationFrames) {
                return false;
            }

            this.elapsedFrames = 0;
            if (this.shakingBackground) {
                background.setPosition(this.backgroundX, this.backgroundY);
            }

            if (this.shakingSprite) {
                sprites.get(slot).setPosition(this.spriteX, this.spriteY);
            }

            this.shakingBackground = false;
            this.shakingSprite = false;
            return true;
        } catch (Exception failure) {
            // The original ignores failures here, such as a missing sprite.
            return false;
        }
    }

    /**
     * Save every character position for ShakeALL.
     *
     * Return false without starting when no character exists.
     */
    boolean startShakeAll(EventSprites sprites, int frames) {
        int count = sprites.count();
        if (count <= 0) {
            return false;
        }

        this.allX = new int[count];
        this.allY = new int[count];
        for (int slot = 0; slot < count; slot++) {
            this.allX[slot] = sprites.get(slot).x;
            this.allY[slot] = sprites.get(slot).y;
        }

        this.durationFrames = frames;
        return true;
    }

    /** Advance ShakeALL. Return true on the update that ends it. */
    boolean updateAll(EventSprites sprites) {
        int offset = this.phase ? 1 : -1;
        for (int slot = 0; slot < sprites.count(); slot++) {
            this.moveAllSprite(sprites.get(slot), slot, offset);
        }

        this.phase = !this.phase;
        this.elapsedFrames++;
        if (this.elapsedFrames <= this.durationFrames) {
            return false;
        }

        this.elapsedFrames = 0;
        for (int slot = 0; slot < sprites.count(); slot++) {
            this.moveAllSprite(sprites.get(slot), slot, 0);
        }

        return true;
    }

    private void moveAllSprite(AnimatedSprite sprite, int slot, int offset) {
        sprite.setPosition(this.allX[slot] + offset, this.allY[slot] + offset);
    }
}
