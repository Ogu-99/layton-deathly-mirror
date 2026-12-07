package scene;

import c.AnimatedSprite;
import c.AudioPlayer;
import c.EventScript;
import c.GameStrings;
import c.ResourceArchive;
import c.SceneGraph;
import c.SpriteBundle;

/**
 * Character and object sprites placed by event script commands.
 *
 * A slot keeps the character ID, position, animation, bundle object index
 * and playback mode of the command that created or last moved it. Slots are
 * never removed during an event. A slot whose bundle was missing keeps its
 * ID but has no sprite. AddSprite already fails when it shows that slot.
 * Later commands on that ID fail as well. EventScene ignores these
 * failures.
 *
 * The voice fields follow the sprite that lip-syncs a Voice tag. The voice
 * fields and the last parsed bundle persist across event entries.
 */
final class EventSprites {
    /** Slots allocated on each event entry. A 17th addition throws. */
    private static final int CAPACITY = 16;

    /** AddSprite plays characters 50 and 51 as opening portraits. */
    private static final int OPENING_LAYTON_ID = 50;
    private static final int OPENING_LUKE_ID = 51;

    /** AnimatedSprite flags 0x101: restart and loop. */
    static final int RESTART_LOOP = 257;

    /** AnimatedSprite flags 0x112: restart, play once, hold the last frame. */
    static final int RESTART_ONCE_HOLD = 274;

    /** Voice tags animate the character whose ID is the speaker ID plus 50. */
    private static final int VOICE_ID_OFFSET = 50;

    private int count;
    private int[] characterIds;
    private int[] xs;
    private int[] ys;
    private int[] animations;
    private int[] objectIndices;
    private int[] playbackModes;
    private AnimatedSprite[] sprites;

    /** The most recently parsed bundle. Release disposes only this one. */
    private SpriteBundle lastBundle;

    private int openingLaytonSlot = -1;
    private int openingLukeSlot = -1;

    private boolean voicePlaying = false;
    private int voiceSlot = 0;

    /** Animation set by the latest Voice tag or by AddSprite on an old slot. */
    private int voiceAnimation = 0;

    /** Allocate empty slots for a new event entry. */
    void reset() {
        this.openingLaytonSlot = -1;
        this.openingLukeSlot = -1;
        this.count = 0;
        this.characterIds = new int[CAPACITY];
        this.xs = new int[CAPACITY];
        this.ys = new int[CAPACITY];
        this.animations = new int[CAPACITY];
        this.objectIndices = new int[CAPACITY];
        this.playbackModes = new int[CAPACITY];
        this.sprites = new AnimatedSprite[CAPACITY];
    }

    int count() {
        return this.count;
    }

    /** Return the sprite in a slot. A failed bundle load leaves it null. */
    AnimatedSprite get(int slot) {
        return this.sprites[slot];
    }

    /** Return the first slot with the character ID, or -1. */
    int find(int characterId) {
        for (int slot = 0; slot < this.count; slot++) {
            if (this.characterIds[slot] == characterId) {
                return slot;
            }
        }

        return -1;
    }

    /** Return the first slot with both IDs, or -1. */
    int find(int characterId, int objectIndex) {
        for (int slot = 0; slot < this.count; slot++) {
            if (this.characterIds[slot] == characterId && this.objectIndices[slot] == objectIndex) {
                return slot;
            }
        }

        return -1;
    }

    /**
     * Apply AddObject: update the slot with both IDs or append a new one.
     *
     * Characters 52 to 55 load {@code bg_op01.dat} to {@code bg_op04.dat}.
     * Characters 50 and 51 load the opening portraits. Others load
     * {@code cNN.dat}. A new slot is counted even when its bundle is
     * missing.
     */
    void addObject(EventScript script, SceneGraph graph, ResourceArchive resources) {
        if (this.find(script.targetId, script.objectIndex) != -1) {
            int slot = this.find(script.targetId, script.objectIndex);
            this.xs[slot] = script.x;
            this.ys[slot] = script.y;
            this.animations[slot] = script.animationIndex;
            this.playbackModes[slot] = script.playbackMode;
            this.sprites[slot].setAnimation(this.animations[slot]);
            this.sprites[slot].setPlayback(playbackFlags(script.playbackMode));
            this.sprites[slot].setPosition(this.xs[slot], this.ys[slot]);
            return;
        }

        this.characterIds[this.count] = script.targetId;
        this.xs[this.count] = script.x;
        this.ys[this.count] = script.y;
        this.animations[this.count] = script.animationIndex;
        this.objectIndices[this.count] = script.objectIndex;
        this.playbackModes[this.count] = script.playbackMode;
        byte[] bundle = resources.data(objectBundleName(script.targetId));
        if (bundle != null) {
            AnimatedSprite sprite = this.createSprite(bundle, this.objectIndices[this.count], script.animationIndex);
            sprite.setPlayback(playbackFlags(script.playbackMode));
            graph.addChildAt(sprite, script.x, script.y);
        }

        this.count++;
    }

    /**
     * Apply AddSprite: append a character or move and restart an old one.
     *
     * A new opening portrait loops. Other new characters show the last
     * frame of their animation without playing it. The sprite becomes
     * visible in both cases.
     */
    void addSprite(EventScript script, SceneGraph graph, ResourceArchive resources) {
        if (this.find(script.targetId) == -1) {
            this.appendCharacter(script, graph, resources);
        } else {
            int slot = this.find(script.targetId);
            this.xs[slot] = script.x;
            this.ys[slot] = script.y;
            this.animations[slot] = script.animationIndex;
            this.playbackModes[slot] = 0;
            this.voiceAnimation = script.animationIndex;
            this.sprites[slot].setAnimation(script.animationIndex);
            this.sprites[slot].setPlayback(RESTART_LOOP);
            this.sprites[slot].setPosition(this.xs[slot], this.ys[slot]);
        }

        int slot = this.find(script.targetId);
        if (slot != -1) {
            this.sprites[slot].setVisible(true);
        }
    }

    private void appendCharacter(EventScript script, SceneGraph graph, ResourceArchive resources) {
        int characterId = script.targetId;
        this.characterIds[this.count] = characterId;
        this.xs[this.count] = script.x;
        this.ys[this.count] = script.y;
        this.animations[this.count] = script.animationIndex;
        this.objectIndices[this.count] = 0;
        String bundleName = "c".concat(GameStrings.zeroPad(characterId, 2)).concat(".dat");
        if (characterId == OPENING_LAYTON_ID) {
            bundleName = "op_layton.dat";
            this.openingLaytonSlot = this.count;
        }

        if (characterId == OPENING_LUKE_ID) {
            bundleName = "op_luke.dat";
            this.openingLukeSlot = this.count;
        }

        byte[] bundle = resources.data(bundleName);
        if (bundle != null) {
            AnimatedSprite sprite = this.createSprite(bundle, this.objectIndices[this.count], script.animationIndex);
            if (characterId != OPENING_LAYTON_ID && characterId != OPENING_LUKE_ID) {
                sprite.setPlayback(0);
                sprite.seekLastFrame();
            } else {
                sprite.setPlayback(RESTART_LOOP);
            }

            graph.addChildAt(sprite, script.x, script.y);
        }

        this.count++;
    }

    /** Parse a bundle into the next free slot and remember the bundle. */
    private AnimatedSprite createSprite(byte[] bundle, int objectIndex, int animation) {
        this.lastBundle = SpriteBundle.parse(bundle);
        this.sprites[this.count] = this.lastBundle.createSprite(objectIndex);
        this.sprites[this.count].setAnimation(animation);

        return this.sprites[this.count];
    }

    private static String objectBundleName(int characterId) {
        if (characterId > 51 && characterId < 56) {
            return "bg_op".concat(GameStrings.zeroPad(characterId - 51, 2)).concat(".dat");
        }

        if (characterId == OPENING_LAYTON_ID) {
            return "op_layton.dat";
        }

        if (characterId == OPENING_LUKE_ID) {
            return "op_luke.dat";
        }

        return "c".concat(GameStrings.zeroPad(characterId, 2)).concat(".dat");
    }

    /** Map the AddObject mode to stopped, looping or finite playback. */
    private static int playbackFlags(int playbackMode) {
        if (playbackMode == 0) {
            return 0;
        }

        if (playbackMode == 1) {
            return 1;
        }

        return 2;
    }

    /** Restart a character's animation in a loop. A missing ID throws. */
    void changeAnimation(int characterId, int animation) {
        int slot = this.find(characterId);
        this.sprites[slot].setAnimation(animation);
        this.sprites[slot].setPlayback(RESTART_LOOP);
    }

    /** Toggle a character between unflipped and horizontally flipped. */
    void toggleFlip(int characterId) {
        int slot = this.find(characterId);
        int flipMode = this.sprites[slot].getFlipMode() == 0 ? 1 : 0;
        this.sprites[slot].setFlipMode(flipMode);
    }

    /** Hide both opening portraits once both have been added. */
    void hideOpeningPortraits() {
        if (this.count > 0 && this.openingLaytonSlot >= 0 && this.openingLukeSlot >= 0) {
            this.sprites[this.openingLaytonSlot].setVisible(false);
            this.sprites[this.openingLukeSlot].setVisible(false);
        }
    }

    /**
     * Return the voice sprite to its resting animation after the voice ends.
     *
     * The check runs each update. The voice has ended when channel 3 no
     * longer reports media event 1. The code treats an odd animation as a
     * talking loop and the even animation before it as the resting pose.
     */
    void updateVoice() {
        if (AudioPlayer.getLastMediaEvent(3) != 1 && this.voicePlaying) {
            if (this.voiceAnimation > 0 && this.voiceAnimation % 2 != 0) {
                this.restVoiceSprite();
            }

            this.voicePlaying = false;
        }
    }

    /**
     * Rest the previous voice sprite when another speaker's voice starts.
     */
    void restOtherVoiceSprite(int speakerId) {
        if (this.voicePlaying
            && this.voiceSlot != this.find(speakerId + VOICE_ID_OFFSET)
            && this.voiceAnimation > 0
            && this.voiceAnimation % 2 != 0) {
            this.restVoiceSprite();
        }
    }

    /**
     * Start lip-sync for a Voice tag.
     *
     * The animation text is the decimal tag argument. A negative value keeps
     * the current voice sprite unchanged.
     *
     * @throws NumberFormatException if the tag argument is not a number
     * @throws ArrayIndexOutOfBoundsException if no slot has the speaker ID
     *     plus 50 and the animation is not negative
     */
    void startVoice(int speakerId, String animationText) {
        this.voicePlaying = true;
        this.voiceAnimation = Integer.parseInt(animationText);
        if (this.voiceAnimation >= 0) {
            this.voiceSlot = this.find(speakerId + VOICE_ID_OFFSET);
            this.sprites[this.voiceSlot].setAnimation(this.voiceAnimation);
            this.sprites[this.voiceSlot].setPlayback(RESTART_LOOP);
        }
    }

    private void restVoiceSprite() {
        this.sprites[this.voiceSlot].setAnimation(this.voiceAnimation - 1);
        this.sprites[this.voiceSlot].setPlayback(RESTART_LOOP);
    }

    /**
     * Detach every sprite and dispose the last parsed bundle.
     *
     * The sprite, object index and playback arrays stay allocated. The last
     * bundle is disposed again on the next release if no new bundle was
     * parsed.
     */
    void release(SceneGraph graph) {
        if (this.lastBundle != null) {
            this.lastBundle.dispose();
        }

        for (int slot = 0; slot < this.count; slot++) {
            graph.removeChild(this.sprites[slot]);
            this.sprites[slot] = null;
        }

        this.count = 0;
        this.characterIds = null;
        this.xs = null;
        this.ys = null;
        this.animations = null;
    }
}
