package c;

/** A selection arrow's repeating offset from its menu anchor. */
final class CursorAnimation {
    private CursorAnimation() {
    }

    /**
     * Place a selection arrow around its anchor for one frame of the pulse.
     *
     * The pulse repeats every 20 frames. The offset is 5 pixels for frames
     * 0 through 12 and then steps from -1 to -4. Frames 17 through 19 stay
     * at -4. Flip mode 0 moves the arrow vertically and mode 2 does the
     * same in reverse. Mode 5 moves it horizontally in reverse. Other modes
     * move it horizontally.
     */
    static void position(ImageSprite sprite, int anchorX, int anchorY, int frame) {
        int phase = frame % 20;
        int offset = phase < 13 ? 5 : phase < 17 ? -(phase - 12) : -4;
        int offsetX = offset;
        int offsetY = 0;
        switch (sprite.getFlipMode()) {
            case 0:
                offsetX = 0;
                offsetY = offset;
                break;
            case 2:
                offsetX = 0;
                offsetY = -offset;
                break;
            case 5:
                offsetX = -offset;
                break;
            default:
                break;
        }

        sprite.setPosition(anchorX + offsetX, anchorY + offsetY);
    }
}
