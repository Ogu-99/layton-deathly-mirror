package scene;

import static scene.PuzzleScene.SOUND_CORRECT;
import static scene.PuzzleScene.SOUND_INCORRECT;
import static scene.PuzzleScene.SOUND_JUDGMENT;
import static scene.PuzzleScene.SOUND_MUSIC;

import c.AudioPlayer;
import c.GameRandom;
import com.nttdocomo.ui.MediaSound;
import nazo.PuzzleArchive;

/**
 * Timed sounds and the result cue that follow a submitted answer.
 *
 * Each cue has a deadline on a clock that counts puzzle scene updates.
 * The common archive supplies the delays in updates. A cue fires once on
 * the first poll at or after its deadline.
 */
final class JudgmentCues {
    private static final int JUDGING_VOICE = 0;
    private static final int JUDGMENT_SOUND = 1;
    private static final int RESULT_PAGES = 2;
    private static final int MUSIC_FADE = 3;
    private static final int RESULT_VOICE = 4;
    private static final int RESULT_SOUND = 5;
    private static final int MUSIC_RESUME = 6;
    private static final int CUE_COUNT = 7;

    // First sound of each group of three voice lines, per judge variant.
    // The chapter 1 common archive leaves all of these sounds empty.
    private static final int JUDGING_VOICES = 11;
    private static final int CORRECT_VOICES = 14;
    private static final int INCORRECT_VOICES = 17;
    private static final int OTHER_JUDGING_VOICES = 20;
    private static final int OTHER_CORRECT_VOICES = 23;
    private static final int OTHER_INCORRECT_VOICES = 26;

    private final PuzzleScene scene;
    private final PuzzleJudgment judgment;

    /**
     * Delay of each cue in updates. Entries 1 through 6 belong to cues 0
     * through 5 and entry 8 to the music resume. Entries 0 and 7 are unused.
     */
    private int[] delays;
    /** Clock value of each pending cue. Zero means not pending. */
    private long[] deadlines;
    private long clock;

    JudgmentCues(PuzzleScene scene, PuzzleJudgment judgment) {
        this.scene = scene;
        this.judgment = judgment;
    }

    /**
     * Read the eight cue delays. They follow the 30 sound entries in the
     * common int table.
     */
    void readDelays(PuzzleArchive commonArchive) {
        int[] table = commonArchive.intValues;
        delays = new int[9];
        for (int index = 0; index < 8; index++) {
            delays[index + 1] = table[table[0] + 30 + index];
        }
    }

    /** Count one update. The clock wraps to zero before it overflows. */
    void advanceClock() {
        clock++;
        if (clock >= Long.MAX_VALUE) {
            clock = 0L;
        }
    }

    /** Schedule every cue from the current clock. Pending cues restart. */
    void schedule() {
        startCue(JUDGING_VOICE, delays[1]);
        startCue(JUDGMENT_SOUND, delays[2]);
        startCue(RESULT_PAGES, delays[3]);
        startCue(MUSIC_FADE, delays[4]);
        startCue(RESULT_VOICE, delays[5]);
        startCue(RESULT_SOUND, delays[6]);
        startCue(MUSIC_RESUME, delays[8]);
    }

    /** Return true once when the result pages are due. */
    boolean resultDue() {
        return consumeCue(RESULT_PAGES);
    }

    /**
     * Fire the due sound and music cues.
     *
     * In a call where the music fade cue does not fire, advance the running
     * volume fade instead. The music stops when that fade completes.
     */
    void play() {
        MediaSound[] sounds = scene.sounds;
        int result = judgment.result;
        boolean firstVariant = judgment.judgeVariant == 0;
        if (consumeCue(JUDGING_VOICE)) {
            int first = firstVariant ? JUDGING_VOICES : OTHER_JUDGING_VOICES;
            AudioPlayer.play(1, sounds[randomVoice(first)], 100);
        }

        if (consumeCue(MUSIC_FADE)) {
            AudioPlayer.startVolumeFade(0, 0, 2);
        } else if (AudioPlayer.advanceVolumeFade(0) == 2) {
            AudioPlayer.setChannelVolume(0, 100);
            AudioPlayer.stop(0);
        }

        if (consumeCue(JUDGMENT_SOUND)) {
            AudioPlayer.play(3, sounds[SOUND_JUDGMENT], 100);
        }

        if (consumeCue(RESULT_SOUND)) {
            if (result == PuzzleJudgment.CORRECT) {
                AudioPlayer.play(1, sounds[SOUND_CORRECT], 100);
            } else if (result == PuzzleJudgment.INCORRECT) {
                AudioPlayer.play(1, sounds[SOUND_INCORRECT], 100);
            }
        }

        if (consumeCue(RESULT_VOICE)) {
            if (result == PuzzleJudgment.CORRECT) {
                int first = firstVariant ? CORRECT_VOICES : OTHER_CORRECT_VOICES;
                AudioPlayer.play(2, sounds[randomVoice(first)], 100);
            } else if (result == PuzzleJudgment.INCORRECT) {
                int first = firstVariant ? INCORRECT_VOICES : OTHER_INCORRECT_VOICES;
                AudioPlayer.play(2, sounds[randomVoice(first)], 100);
            }
        }

        // A first-time correct answer skips this restart. The earned page
        // starts the music instead.
        if (consumeCue(MUSIC_RESUME) && (PuzzleProgress.puzzleSolved || result != PuzzleJudgment.CORRECT)) {
            AudioPlayer.playResumable(0, sounds[SOUND_MUSIC], 100);
        }
    }

    void releaseTimers() {
        deadlines = null;
        delays = null;
    }

    private static int randomVoice(int firstSound) {
        return firstSound + GameRandom.nextInt(3);
    }

    private void startCue(int cue, int delayUpdates) {
        if (deadlines == null) {
            deadlines = new long[CUE_COUNT];
        }

        deadlines[cue] = clock + delayUpdates;
    }

    /**
     * Return true if the cue is due and clear its deadline.
     *
     * A deadline equal to zero counts as not pending. That can happen
     * after the clock wraps.
     */
    private boolean consumeCue(int cue) {
        if (deadlines[cue] == 0L) {
            return false;
        }

        if (deadlines[cue] <= clock) {
            deadlines[cue] = 0L;
        }

        return deadlines[cue] == 0L;
    }
}
