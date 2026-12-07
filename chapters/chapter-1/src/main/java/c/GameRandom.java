package c;

import java.util.Random;

/** Shared random sequence used by room pot animations and judgment cues. */
public final class GameRandom {
    static Random random = new Random();

    /**
     * Return a nonnegative value below a positive bound.
     *
     * The game shifts each random int right by one with zero fill before
     * taking the remainder. Keep this sequence and its modulo bias.
     * A zero bound throws {@code ArithmeticException} after consuming one
     * draw.
     */
    public static int nextInt(int bound) {
        return (random.nextInt() >>> 1) % bound;
    }
}
