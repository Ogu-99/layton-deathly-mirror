package c;

import com.nttdocomo.fs.File;
import com.nttdocomo.opt.device.MediaPlayer;

/** Playback of external media files through the phone system player. */
public final class ExternalMediaPlayer {
    private MediaPlayer player = MediaPlayer.getMediaPlayer();

    /** Ask the phone to play the file. Playback failures are ignored. */
    public final void play(File file) {
        try {
            // The original tests result codes 97 and 98 but acts on neither.
            switch (this.player.play(file)) {
                case 97:
                case 98:
                    return;
            }
        } catch (Exception failure) {
            // The original game ignores a failed play request.
        }
    }
}
