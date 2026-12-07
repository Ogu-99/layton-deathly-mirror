package data;

import c.AudioPlayer;
import c.Scratchpad;
import c.VibrationController;
import com.nttdocomo.ui.IApplication;

/**
 * Sound and vibration preferences stored in the shared save header.
 *
 * Save file byte 2 holds the volume level and byte 3 holds the vibration
 * flag. Byte 4 holds the volume level that unmuting restores.
 */
public final class GameSettings {
    private GameSettings() {
    }

    /**
     * Restore volume and vibration from save file bytes 2 and 3.
     *
     * A failed read terminates the application.
     */
    public static void load() {
        byte[] bytes = new byte[2];
        if ((bytes = Scratchpad.read(2, bytes.length)) == null) {
            IApplication.getCurrentApp().terminate();
        }

        AudioPlayer.setVolumeLevel(bytes[0]);
        VibrationController.enabled = bytes[1] == 0;
    }

    /** Write both sound and vibration preferences to the shared header. */
    public static void save() {
        byte[] bytes = new byte[2];

        for (int index = 0; index < bytes.length; index++) {
            bytes[index] = (byte) encodedSetting(index);
        }

        Scratchpad.write(2, bytes);
    }

    /** Write setting zero for volume or setting one for vibration. */
    public static void saveSetting(int index) {
        byte value = (byte)encodedSetting(index);
        Scratchpad.writeByte(2 + index, value);
    }

    /**
     * Encode a setting as stored in the save header.
     *
     * Vibration is stored as 0 when enabled and 1 when disabled.
     */
    private static int encodedSetting(int index) {
        int value = 0;
        switch (index) {
            case 0:
                value = AudioPlayer.getVolumeLevel();
                break;
            case 1:
                value = VibrationController.enabled ? 0 : 1;
        }

        return value;
    }

    /** Store the volume level restored when the player unmutes. */
    public static void saveUnmutedVolume(int level) {
        Scratchpad.writeByte(4, (byte)level);
    }

    /** Read the volume level that unmuting restores from header byte 4. */
    public static byte loadUnmutedVolume() {
        return Scratchpad.read(4, 1)[0];
    }
}
