package c;

import com.nttdocomo.ui.AudioPresenter;
import com.nttdocomo.ui.MediaListener;
import com.nttdocomo.ui.MediaPresenter;
import com.nttdocomo.ui.MediaSound;
import data.GameSettings;

/**
 * Four phone audio channels with volume, resume policy and media events.
 *
 * Channels are numbered 0 through 3. Sounds belong to their resource
 * archives. Stopping a channel clears its resume state but does not
 * dispose its sound. The phone's playback mode is independent of the
 * restart-on-resume flag.
 *
 * A sound becomes remembered when a resumable play starts it. Requesting
 * a remembered sound again updates its volume and resume policy without
 * replaying it. Each play method returns false for a null sound or when
 * the phone rejects the sound. A failure while attaching the first sound
 * to a channel reaches the caller as an exception. A true play result
 * does not guarantee that the separate volume update succeeded.
 */
public final class AudioPlayer implements MediaListener {
    private static final AudioPlayer listener = new AudioPlayer();
    private static final int CHANNEL_COUNT = 4;
    // The four menu levels map to these percentages of channel volume.
    private static final int[] VOLUME_LEVELS = {0, 40, 70, 100};
    private static int volumeLevel = 3;
    private static final AudioPresenter[] presenters = new AudioPresenter[CHANNEL_COUNT];
    private static final int[] channelVolumes;
    private static final boolean[] restartOnResume;
    private static final int[] lastMediaEvents;
    private static final MediaSound[] rememberedSounds;
    private static final VolumeFade fade = new VolumeFade();

    static {
        for (int channel = 0; channel < CHANNEL_COUNT; channel++) {
            presenters[channel] = AudioPresenter.getAudioPresenter();
            presenters[channel].setMediaListener(listener);
        }

        // The original registers each listener before it allocates the
        // channel arrays. Keep that order in case a callback comes at once.
        channelVolumes = new int[CHANNEL_COUNT];
        restartOnResume = new boolean[CHANNEL_COUNT];
        lastMediaEvents = new int[CHANNEL_COUNT];
        rememberedSounds = new MediaSound[CHANNEL_COUNT];
    }

    /** Play in mode zero and restart the channel after application resume. */
    public static boolean playResumable(int channel, MediaSound sound, int volumePercent) {
        return play(channel, sound, volumePercent, 0, true);
    }

    /** Play in the supplied phone mode and restart after application resume. */
    public static boolean playResumable(int channel, MediaSound sound, int volumePercent, int playMode) {
        return play(channel, sound, volumePercent, playMode, true);
    }

    /** Play in mode zero without requesting a restart after resume. */
    public static boolean play(int channel, MediaSound sound, int volumePercent) {
        return play(channel, sound, volumePercent, 0, false);
    }

    /** Play in the supplied phone mode without restarting after resume. */
    public static boolean play(int channel, MediaSound sound, int volumePercent, int playMode) {
        return play(channel, sound, volumePercent, playMode, false);
    }

    private static boolean play(
        int channel,
        MediaSound sound,
        int volumePercent,
        int playMode,
        boolean resume
    ) {
        boolean accepted = prepareSound(channel, sound);
        try {
            if (!accepted) {
                return false;
            }

            setChannelVolume(channel, volumePercent);
            // A remembered sound changes volume and policy without replaying.
            if (rememberedSounds[channel] == sound) {
                restartOnResume[channel] = resume;
                return true;
            }

            accepted = startChannel(channel, playMode);
            if (!accepted) {
                return false;
            }

            restartOnResume[channel] = resume;
            if (resume) {
                rememberedSounds[channel] = sound;
            }
        } catch (Throwable error) {
            reportFailure("Play audio", error);
        }

        return accepted;
    }

    /** Stop a channel and clear its resume state. Return false on failure. */
    public static boolean stop(int channel) {
        try {
            presenters[channel].pause();
            presenters[channel].stop();
            lastMediaEvents[channel] = -2;
            restartOnResume[channel] = false;
            rememberedSounds[channel] = null;
            return true;
        } catch (Throwable error) {
            reportFailure("Stop audio", error);
            return false;
        }
    }

    /** Stop channels in order. Return false at the first failed stop. */
    public static boolean stopAll() {
        for (int channel = 0; channel < CHANNEL_COUNT; channel++) {
            if (!stop(channel)) {
                return false;
            }
        }

        return true;
    }

    /** Select menu level 0 through 3. Values above 3 use the loudest level. */
    public static void setVolumeLevel(int level) {
        if (level >= VOLUME_LEVELS.length) {
            level = VOLUME_LEVELS.length - 1;
        }

        volumeLevel = level;
        for (int channel = 0; channel < CHANNEL_COUNT; channel++) {
            applyVolume(channel);
        }
    }

    /** Store a channel percentage and apply the current menu volume level. */
    public static void setChannelVolume(int channel, int volumePercent) {
        channelVolumes[channel] = volumePercent;
        applyVolume(channel);
    }

    /** Replace the shared fade using this channel's stored starting volume. */
    public static void startVolumeFade(int channel, int targetPercent, int stepPercent) {
        fade.start(channelVolumes[channel], targetPercent, stepPercent);
    }

    /**
     * Apply the next shared fade step to this channel.
     *
     * Return zero when idle, one while advancing or two on completion.
     * Completion applies the target but resets the stored channel volume
     * to 100. A later menu-volume update therefore uses the reset value.
     */
    public static int advanceVolumeFade(int channel) {
        int status = fade.advance();
        if (status == 0) {
            return 0;
        }

        setChannelVolume(channel, fade.currentPercent());
        if (status == 2) {
            channelVolumes[channel] = 100;
        }

        return status;
    }

    private static boolean prepareSound(int channel, MediaSound sound) {
        if (sound == null) {
            return false;
        }

        // The first attachment was outside the phone-error catch in the
        // original. Preserve that boundary rather than hiding its failures.
        if (presenters[channel].getMediaResource() == null) {
            presenters[channel].setSound(sound);
        } else if (!presenters[channel].getMediaResource().equals(sound)) {
            try {
                stop(channel);
                presenters[channel].setSound(sound);
            } catch (Throwable error) {
                reportFailure("Attach audio", error);
                return false;
            }
        }

        return true;
    }

    private static boolean startChannel(int channel, int playMode) {
        try {
            presenters[channel].play(playMode);
            lastMediaEvents[channel] = -1;
            return true;
        } catch (Throwable error) {
            reportFailure("Start audio", error);
            return false;
        }
    }

    private static void applyVolume(int channel) {
        int volumePercent = channelVolumes[channel];
        try {
            // Multiply before dividing, including the original int overflow.
            int scaledPercent = VOLUME_LEVELS[volumeLevel] * volumePercent / 100;
            int clampedPercent = Math.max(0, Math.min(100, scaledPercent));
            presenters[channel].setAttribute(AudioPresenter.SET_VOLUME, clampedPercent);
        } catch (Throwable error) {
            reportFailure("Set audio volume", error);
        }
    }

    /** Restart marked channels in mode zero and stop the other channels. */
    public static void resumeChannels() {
        try {
            for (int channel = 0; channel < CHANNEL_COUNT; channel++) {
                if (restartOnResume[channel]) {
                    startChannel(channel, 0);
                } else {
                    stop(channel);
                    lastMediaEvents[channel] = AudioPresenter.AUDIO_STOPPED;
                }
            }
        } catch (Throwable error) {
            reportFailure("Resume audio", error);
        }
    }

    @Override
    public void mediaAction(MediaPresenter presenter, int event, int eventData) {
        try {
            for (int channel = 0; channel < CHANNEL_COUNT; channel++) {
                if (presenter.equals(presenters[channel])) {
                    lastMediaEvents[channel] = event;
                }
            }
        } catch (Throwable error) {
            reportFailure("Read audio event", error);
        }
    }

    /** Return the menu volume level, 0 (mute) through 3 (loudest). */
    public static int getVolumeLevel() {
        return volumeLevel;
    }

    /**
     * Return the last phone event, or -1 after play and -2 after stop.
     *
     * Untouched channels start at zero. A channel that
     * {@link #resumeChannels} stopped holds the phone's
     * {@code AUDIO_STOPPED} event instead of -2.
     */
    public static int getLastMediaEvent(int channel) {
        return lastMediaEvents[channel];
    }

    /**
     * Mute, or restore the saved unmuted level when already muted.
     *
     * Store the new level in the save header and return it. A failure is
     * reported and the current level is returned.
     */
    public static int toggleMute() {
        try {
            volumeLevel = volumeLevel == 0 ? GameSettings.loadUnmutedVolume() : 0;
            for (int channel = 0; channel < CHANNEL_COUNT; channel++) {
                applyVolume(channel);
            }
            GameSettings.saveSetting(0);
        } catch (Throwable error) {
            reportFailure("Change audio mute", error);
        }

        return volumeLevel;
    }

    private static void reportFailure(String operation, Throwable error) {
        // Phone audio can fail with either exceptions or errors. Keep the
        // original recovery boundaries, but retain diagnostics for debugging.
        System.err.println(operation + " failed: " + error);
    }
}
