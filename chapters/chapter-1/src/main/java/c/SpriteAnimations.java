package c;

/**
 * Frame tables for one "animation" object of a sprite bundle.
 *
 * One object holds several animations. A sprite selects one by index.
 */
public final class SpriteAnimations {
    private SpriteParts parts;
    private int animationCount;
    private int[][][] frames;
    private int[][] frameEndDraws;
    private int[][] partCounts;

    private SpriteAnimations() {
    }

    /**
     * Keep frame tables and cache their part counts and timing thresholds.
     *
     * The array is indexed by animation and then frame. Each frame holds
     * [part index, x offset, y offset] triples followed by one timing
     * threshold. Offsets are pixels. The tables are not copied.
     */
    public static SpriteAnimations create(int[][][] frames, SpriteParts parts) {
        SpriteAnimations animations = new SpriteAnimations();
        animations.frames = frames;
        animations.animationCount = frames.length;
        animations.parts = parts;
        animations.indexFrames();

        return animations;
    }

    private void indexFrames() {
        this.partCounts = new int[this.frames.length][];
        this.frameEndDraws = new int[this.frames.length][];

        for (int animation = 0; animation < this.frames.length; animation++) {
            this.partCounts[animation] = new int[this.frames[animation].length];
            this.frameEndDraws[animation] = new int[this.frames[animation].length];

            for (int frame = 0; frame < this.frames[animation].length; frame++) {
                int[] values = this.frames[animation][frame];
                this.partCounts[animation][frame] = (values.length - 1) / 3;
                this.frameEndDraws[animation][frame] = values[values.length - 1];
            }
        }
    }

    /** Return the shared parts, or null after {@link #release}. */
    public final SpriteParts getParts() {
        return this.parts;
    }

    /** Return how many animations the table holds. */
    public final int getAnimationCount() {
        return this.animationCount;
    }

    /**
     * Read a raw frame value.
     *
     * Part slot n starts at column 3n with its part index. The next two
     * columns are its x and y offsets.
     */
    public final int getFrameValue(int animation, int frame, int column) {
        return this.frames[animation][frame][column];
    }

    /** Return how many parts the frame draws. */
    public final int getPartCount(int animation, int frame) {
        return this.partCounts[animation][frame];
    }

    /**
     * Return the loop-clock threshold for advancing past this frame.
     *
     * The clock counts draws since the loop began. It does not restart when
     * the frame changes.
     */
    public final int getFrameEndDraw(int animation, int frame) {
        return this.frameEndDraws[animation][frame];
    }

    /** Return how many frames the animation has. */
    public final int getFrameCount(int animation) {
        return this.frameEndDraws[animation].length;
    }

    /** Drop table references without disposing the shared images. */
    public final void release() {
        this.parts = null;
        this.frames = null;
        this.frameEndDraws = null;
        this.partCounts = null;
    }
}
