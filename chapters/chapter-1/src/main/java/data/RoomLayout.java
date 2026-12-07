package data;

import c.ResourceArchive;
import c.GameRandom;
import c.DrawableNode;
import c.AnimatedSprite;
import c.SpriteBundle;

/**
 * Background images, placed sprites and pots described by a room script.
 *
 * Objects and pots share a cached sprite bundle. The caller releases that
 * bundle when replacing the room resources. The first bundle stays cached
 * until {@link #releaseSpriteBundle}, even if a later call names another
 * bundle. Nothing clears the pot table. Chapter 1 scripts never add pots.
 */
public final class RoomLayout {
    // The LoadData resource names of the current room script. The value is
    // null when the script names none.
    public String[] resourceNames;
    private SpriteBundle spriteBundle;
    private String backgroundName;
    private boolean backgroundFlipped;
    private int objectCount = 0;
    private int[] objectSpriteIds = new int[16];
    private int[][] objectPositions = new int[16][2];
    private boolean[] objectFlipped = new boolean[16];
    private int potCount = 0;
    private int[] potEventIds = new int[10];
    private int[] potColumns = new int[10];
    private int[] potRows = new int[10];
    private int[][] potPositions = new int[10][2];
    private int[] potStates = new int[10];
    private int[] potAnimationIndices = new int[10];
    private boolean potRandomizationEnabled = true;
    // The first column supplies displayed puzzle IDs. Other columns remain
    // unresolved. This chapter reads the table but never assigns it.
    public String[][] potPuzzleRows;
    private int firstPotPuzzleIndex = 0;

    /** Select a background resource and clear its horizontal flip. */
    public final void setBackground(String name) {
        this.backgroundName = name;
        this.backgroundFlipped = false;
    }

    public final String getBackground() {
        return this.backgroundName;
    }

    public final boolean isBackgroundFlipped() {
        return this.backgroundFlipped;
    }

    public final void toggleBackgroundFlip() {
        this.backgroundFlipped = !this.backgroundFlipped;
    }

    /** Clear background objects. Pot entries and the sprite cache remain. */
    public final void clearObjects() {
        for (int index = 0; index < 16; index++) {
            this.objectSpriteIds[index] = 0;
            this.objectPositions[index][0] = 0;
            this.objectPositions[index][1] = 0;
            this.objectFlipped[index] = false;
        }

        this.objectCount = 0;
    }

    public final int objectCount() {
        return this.objectCount;
    }

    /** Return the live [x, y] position of a background object. */
    public final int[] objectPosition(int index) {
        return this.objectPositions[index];
    }

    /** Append a background sprite. Ignore additions after 16 objects. */
    public final void addObject(int spriteId, int x, int y) {
        if (this.objectCount < 16) {
            this.objectSpriteIds[this.objectCount] = spriteId;
            this.objectPositions[this.objectCount][0] = x;
            this.objectPositions[this.objectCount][1] = y;
            this.objectFlipped[this.objectCount] = false;
            this.objectCount++;
        }
    }

    public final void toggleObjectFlip(int index) {
        this.objectFlipped[index] = !this.objectFlipped[index];
    }

    public final boolean isObjectFlipped(int index) {
        return this.objectFlipped[index];
    }

    /**
     * Build object sprites from the cached bundle. Failed entries stay null.
     */
    public final DrawableNode[] createObjectSprites(ResourceArchive resources, String bundleName) {
        if (this.spriteBundle == null) {
            byte[] bytes = resources.data(bundleName);
            this.spriteBundle = SpriteBundle.parse(bytes);
        }

        DrawableNode[] sprites = new DrawableNode[this.objectCount];

        for (int index = 0; index < this.objectCount; index++) {
            try {
                sprites[index] = this.spriteBundle.createSprite(this.objectSpriteIds[index]);
            } catch (Exception error) {
                // Keep the failed sprite's slot null and continue.
            }
        }

        return sprites;
    }

    /** Release the shared object and pot sprite bundle and clear the cache. */
    public final void releaseSpriteBundle() {
        if (this.spriteBundle != null) {
            this.spriteBundle.dispose();
            this.spriteBundle = null;
        }
    }

    /**
     * Choose whether newly added visible pots receive a random animation.
     *
     * When disabled, a new pot keeps the animation index that an earlier
     * pot left in the same slot.
     */
    public final void setPotRandomizationEnabled(boolean enabled) {
        this.potRandomizationEnabled = enabled;
    }

    /**
     * Create sprites for pots whose state is zero.
     *
     * Kind zero uses animated bundle sprite 1 with each pot's animation
     * index. An index of -1 is stored back as zero first. Any other kind
     * uses plain bundle sprite 0.
     */
    public final DrawableNode[] createPotSprites(ResourceArchive resources, String bundleName, int spriteKind) {
        if (this.spriteBundle == null) {
            byte[] bytes = resources.data(bundleName);
            this.spriteBundle = SpriteBundle.parse(bytes);
        }

        int visibleCount = this.potCount;

        for (int index = 0; index < this.potCount; index++) {
            if (this.potStates[index] != 0) {
                visibleCount--;
            }
        }

        DrawableNode[] sprites = new DrawableNode[visibleCount];
        int pot = 0;
        int sprite = 0;

        while (pot < this.potCount) {
            if (spriteKind == 0) {
                if (this.potStates[pot] == 0) {
                    sprites[sprite] = this.spriteBundle.createSprite(1);
                    if (this.potAnimationIndices[pot] == -1) {
                        this.potAnimationIndices[pot] = 0;
                    }

                    ((AnimatedSprite)sprites[sprite]).setAnimation(this.potAnimationIndices[pot]);
                    sprite++;
                }
            } else if (this.potStates[pot] == 0) {
                sprites[sprite] = this.spriteBundle.createSprite(0);
                sprite++;
            }

            pot++;
        }

        return sprites;
    }

    /** Append an addPot entry. Ignore additions after ten pots. */
    public final void addPot(int eventId, int column, int row, int x, int y, int state) {
        if (this.potCount < 10) {
            this.potEventIds[this.potCount] = eventId;
            this.potColumns[this.potCount] = column;
            this.potRows[this.potCount] = row;
            this.potPositions[this.potCount][0] = x;
            this.potPositions[this.potCount][1] = y;
            this.potStates[this.potCount] = state;
            if (this.potStates[this.potCount] == 0) {
                if (this.potRandomizationEnabled) {
                    this.potAnimationIndices[this.potCount] = GameRandom.nextInt(5);
                }
            } else {
                this.potAnimationIndices[this.potCount] = -1;
            }

            this.potCount++;
        }
    }

    public final int potCount() {
        return this.potCount;
    }

    /** Return the live [x, y] position of a pot in room pixels. */
    public final int[] potPosition(int index) {
        return this.potPositions[index];
    }

    /** Return the addPot state. Only state zero creates a visible sprite. */
    public final int potState(int index) {
        return this.potStates[index];
    }

    /** Return the initial index into the pot puzzle rows. It is always 0. */
    public final int firstPotPuzzleIndex() {
        return this.firstPotPuzzleIndex;
    }

    /** Advance a pot puzzle row index and wrap. Null rows return zero. */
    public final int nextPotPuzzleIndex(int index) {
        if (this.potPuzzleRows == null) {
            return 0;
        }

        if (++index >= this.potPuzzleRows.length) {
            index = 0;
        }

        return index;
    }
}
