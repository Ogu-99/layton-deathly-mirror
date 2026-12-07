package nazo;

import com.nttdocomo.ui.MediaImage;
import com.nttdocomo.ui.MediaManager;
import com.nttdocomo.ui.MediaSound;
import com.nttdocomo.ui.PalettedImage;
import java.io.DataInputStream;
import java.io.IOException;

/**
 * Reads the "res" section of a {@link PuzzleArchive}.
 *
 * The section holds a count and then named resources with byte lengths.
 * Images (.gif and .jpg), sounds (.mld) and raw data (.dat) each fill the
 * next resource slot. A resource that fails to load or has another
 * extension fills no slot. Slot indices then drift from entry indices.
 */
final class PuzzleResourceReader {
    /**
     * Judgment backgrounds and voices for judgment sets 0 and 1.
     *
     * "Hantei" is the judgment voice, "Seikai" correct and "Huseikai"
     * incorrect. The archive stores null for each name in the set that the
     * puzzle does not use. Chapter 1 stores its backgrounds as .gif files
     * and has no judgment voices. No chapter 1 resource matches these names.
     */
    private static final String[][] JUDGMENT_RESOURCES = new String[][]{
        {
            "bg_judge_a00.jpg", "bg_judge_a01.jpg", "bg_judge_a03.jpg", "bg_judge_a04.jpg",
            "bg_judge_a06.jpg", "bg_judge_a07.jpg", "bg_judge_a09.jpg", "bg_judge_a10.jpg",
            "bg_judge_a11.jpg", "bg_judge_a13.jpg", "bg_judge_a14.jpg", "bg_judge_a16.jpg",
            "bg_judge_a17.jpg", "bg_judge_a19.jpg", "bg_judge_a02.jpg", "bg_judge_a05.jpg",
            "bg_judge_a08.jpg", "bg_judge_a12.jpg", "bg_judge_a15.jpg", "bg_judge_a18.jpg",
            "SP_V_R_Hantei_050.mld", "SP_V_R_Hantei_051.mld", "SP_V_R_Hantei_052.mld",
            "SP_V_R_Seikai_060.mld", "SP_V_R_Seikai_061.mld", "SP_V_R_Seikai_062.mld",
            "SP_V_R_Huseikai_070.mld", "SP_V_R_Huseikai_071.mld", "SP_V_R_Huseikai_072.mld"
        },
        {
            "bg_judge_b00.jpg", "bg_judge_b01.jpg", "bg_judge_b03.jpg", "bg_judge_b04.jpg",
            "bg_judge_b06.jpg", "bg_judge_b07.jpg", "bg_judge_b09.jpg", "bg_judge_b10.jpg",
            "bg_judge_b11.jpg", "bg_judge_b13.jpg", "bg_judge_b14.jpg", "bg_judge_b16.jpg",
            "bg_judge_b17.jpg", "bg_judge_b19.jpg", "bg_judge_b02.jpg", "bg_judge_b05.jpg",
            "bg_judge_b08.jpg", "bg_judge_b12.jpg", "bg_judge_b15.jpg", "bg_judge_b18.jpg",
            "SP_V_L_Hantei_055.mld", "SP_V_L_Hantei_056.mld", "SP_V_L_Hantei_057.mld",
            "SP_V_L_Seikai_065.mld", "SP_V_L_Seikai_066.mld", "SP_V_L_Seikai_067.mld",
            "SP_V_L_Huseikai_075.mld", "SP_V_L_Huseikai_076.mld", "SP_V_L_Huseikai_077.mld"
        }
    };

    /**
     * Judgment set whose resources are skipped. The puzzle loader sets it to
     * 1 minus the puzzle's set before it loads the resources of either file.
     * A value other than 0 or 1 makes every resource lookup in this table
     * throw.
     */
    static int unusedJudgmentSet = 0;

    private PuzzleResourceReader() {
    }

    /**
     * Read every resource of the section.
     *
     * A "pimg" object must come first for any image to load as paletted.
     * Resource bytes do not count toward the section byte count.
     */
    static void readSection(PuzzleArchive archive, DataInputStream input) throws IOException {
        int count = archive.readInt(input);
        archive.nextResourceSlot = 0;
        archive.resources = new Object[count];
        archive.resourceNames = new String[count];

        for (int entry = 0; entry < count; entry++) {
            archive.resourceNames[entry] = archive.readString(input);
            byte[] bytes = new byte[archive.readInt(input)];
            input.read(bytes);
            loadResource(archive, archive.resourceNames[entry], bytes);
        }
    }

    private static void loadResource(PuzzleArchive archive, String name, byte[] bytes) {
        if (name.indexOf(".gif") != -1 || name.indexOf(".jpg") != -1) {
            loadImage(archive, name, bytes);
        } else if (name.indexOf(".mld") != -1) {
            loadSound(archive, name, bytes);
        } else if (name.indexOf(".dat") != -1) {
            store(archive, bytes);
        }
    }

    private static void loadImage(PuzzleArchive archive, String name, byte[] bytes) {
        String[] palettedNames = archive.palettedImageNames;
        if (palettedNames != null) {
            for (int entry = 0; entry < palettedNames.length; entry++) {
                if (palettedNames[entry].equals(name)) {
                    try {
                        store(archive, PalettedImage.createPalettedImage(bytes));
                    } catch (Throwable failure) {
                        // The original discards every failure here.
                    }
                    return;
                }
            }
        }

        try {
            if (isUnusedJudgmentResource(name)) {
                store(archive, null);
                return;
            }

            MediaImage media = MediaManager.getImage(bytes);
            media.use();
            store(archive, media.getImage());
        } catch (Throwable failure) {
            // A failed image fills no slot.
        }
    }

    private static void loadSound(PuzzleArchive archive, String name, byte[] bytes) {
        // As in the original, this check is outside the try block. An invalid
        // judgment set therefore aborts the whole file here. An image load
        // swallows the same failure.
        if (isUnusedJudgmentResource(name)) {
            store(archive, null);
            return;
        }

        try {
            MediaSound sound = MediaManager.getSound(bytes);
            sound.use();
            store(archive, sound);
        } catch (Throwable failure) {
            // A failed sound fills no slot.
        }
    }

    private static boolean isUnusedJudgmentResource(String name) {
        String[] unusedNames = JUDGMENT_RESOURCES[unusedJudgmentSet];
        for (int entry = 0; entry < unusedNames.length; entry++) {
            if (unusedNames[entry].equals(name)) {
                return true;
            }
        }

        return false;
    }

    private static void store(PuzzleArchive archive, Object resource) {
        archive.resources[archive.nextResourceSlot] = resource;
        archive.nextResourceSlot++;
    }
}
