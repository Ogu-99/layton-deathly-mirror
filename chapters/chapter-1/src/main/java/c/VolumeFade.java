package c;

/** The single volume ramp shared by all four audio channels. */
final class VolumeFade {
    private int targetPercent;
    private int currentPercent;
    private int stepPercent;
    private boolean active;

    /**
     * Replace any running ramp with a new one.
     *
     * Values are percentages of channel volume. Each {@link #advance} call
     * moves by one step.
     */
    void start(int initialPercent, int targetPercent, int stepPercent) {
        this.currentPercent = initialPercent;
        this.targetPercent = targetPercent;
        this.stepPercent = stepPercent;
        active = true;
    }

    /**
     * Advance the ramp. Return 0 when idle, 1 while advancing or 2 on
     * completion.
     *
     * An upward ramp reports completion on the call after reaching its
     * target. A downward ramp completes on the call that reaches its target.
     * Keep that distinction because puzzle scenes branch on these results.
     */
    int advance() {
        if (!active) {
            return 0;
        }

        if (currentPercent > targetPercent) {
            currentPercent -= stepPercent;
            if (currentPercent <= targetPercent) {
                currentPercent = targetPercent;
            }
        }

        if (currentPercent < targetPercent) {
            currentPercent += stepPercent;
            if (currentPercent >= targetPercent) {
                currentPercent = targetPercent;
            }
        } else if (currentPercent == targetPercent) {
            active = false;
            return 2;
        }

        return 1;
    }

    int currentPercent() {
        return currentPercent;
    }
}
