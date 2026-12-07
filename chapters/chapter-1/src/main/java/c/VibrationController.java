package c;

import com.nttdocomo.ui.PhoneSystem;

/**
 * Frame-counted phone vibration that scenes request.
 *
 * The game loop calls update once per frame. A request keeps the phone
 * vibrating for its whole duration. A new request replaces the active one.
 * Disabling vibration cancels an active request on the next update.
 */
public final class VibrationController {
    private static int outputState = 0;
    private static int durationFrames = 0;
    private static int elapsedFrames = 0;
    private static int onFrames = 1;
    private static int offFrames = 0;
    /** The saved vibration preference. Settings load and the options set it. */
    public static boolean enabled = true;

    /** Start a request lasting the given number of frame updates. */
    public static void start(int frames) {
        durationFrames = frames;
        elapsedFrames = 0;
        setPulseFrames(1, 0);
    }

    private static void setPulseFrames(int on, int off) {
        onFrames = on;
        offFrames = off;
    }

    private static void stop() {
        PhoneSystem.setAttribute(1, 0);
        outputState = 0;
        durationFrames = 0;
        setPulseFrames(1, 0);
    }

    /**
     * Advance the active request and apply changes to the phone output.
     *
     * Without an active request every call switches the vibrator off.
     */
    public static void update() {
        if (elapsedFrames < durationFrames && enabled) {
            int previousState = outputState;
            // The original forces a 100-frame on period with no off period.
            // The output therefore stays on until the request ends.
            onFrames = 100;
            int periodFrames = onFrames + offFrames;
            if (elapsedFrames % periodFrames < onFrames) {
                outputState = 1;
            } else {
                outputState = 0;
            }

            if (previousState != outputState) {
                PhoneSystem.setAttribute(1, outputState);
            }

            elapsedFrames++;
        } else {
            stop();
        }
    }
}
