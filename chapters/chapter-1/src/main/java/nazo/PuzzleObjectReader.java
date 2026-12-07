package nazo;

import c.SceneGraph;
import com.nttdocomo.ui.Image;
import java.io.DataInputStream;
import java.io.IOException;
import scene.ArrangementAnswerScene;
import scene.LineAnswerScene;
import scene.PuzzleScene;
import scene.SwitchAnswerScene;
import scene.TypedAnswerScene;

/**
 * Reads the "obj" section of a {@link PuzzleArchive}.
 *
 * Each object starts with a Shift-JIS name. Most objects then have an int
 * that the game ignores. The first answer object or unrecognized object sets
 * the archive's answer type. Objects are appended to the archive in file
 * order. The "pimg" and "layout" objects are not appended. They configure
 * image loading and the puzzle layout instead.
 */
final class PuzzleObjectReader {
    /** First common int-array slot listing shared images for animations. */
    private static final int SHARED_ANIMATION_IMAGES = 22;
    /** First common int-array slot listing shared images for buttons. */
    private static final int SHARED_BUTTON_IMAGES = 25;

    private PuzzleObjectReader() {
    }

    /**
     * Read objects until the section byte count is used up. The archive
     * holds at most 255 objects across all of its "obj" sections.
     */
    static void readSection(PuzzleArchive archive, SceneGraph graph, DataInputStream input) throws IOException {
        if (archive.objects == null) {
            archive.objectCount = 0;
            archive.objects = new Object[255];
        }

        while (archive.sectionBytesRemaining > 0) {
            String name = archive.readString(input);
            if (name.equals("pimg")) {
                readPalettedImageNames(archive, input);
            } else if (name.equals("layout")) {
                readLayout(archive, input);
            } else if (name.equals("nazoanime")) {
                readImagePages(archive, graph, input);
            } else if (name.equals("anime")) {
                readAnimation(archive, graph, input);
            } else if (name.equals("select")) {
                setAnswerType(archive, PuzzleArchive.ARRANGEMENT_ANSWER);
                archive.addObject(ArrangementAnswerScene.readDefinition(archive, input));
            } else if (name.equals("switch")) {
                setAnswerType(archive, PuzzleArchive.SWITCH_ANSWER);
                archive.addObject(SwitchAnswerScene.readDefinition(archive, input));
            } else if (name.equals("line")) {
                setAnswerType(archive, PuzzleArchive.LINE_ANSWER);
                archive.addObject(LineAnswerScene.readDefinition(archive, input));
            } else if (name.equals("keyboard")) {
                setAnswerType(archive, PuzzleArchive.TYPED_ANSWER);
                archive.addObject(TypedAnswerScene.readDefinition(archive, input));
            } else if (name.equals("button")) {
                setAnswerType(archive, PuzzleArchive.CHOICE_ANSWER);
                readButtons(archive, graph, input);
            } else {
                // Any other name is read as an ignored int and a stored int.
                setAnswerType(archive, PuzzleArchive.UNKNOWN_ANSWER);
                archive.readInt(input);
                archive.addObject(Integer.valueOf(archive.readInt(input)));
            }
        }
    }

    /** Set the answer type unless an earlier object already set it. */
    private static void setAnswerType(PuzzleArchive archive, int answerType) {
        if (archive.answerType == -1) {
            archive.answerType = answerType;
        }
    }

    /**
     * Read the image names that later resource sections load as paletted
     * images. The object must precede the "res" section to take effect.
     */
    private static void readPalettedImageNames(PuzzleArchive archive, DataInputStream input) throws IOException {
        archive.readInt(input);
        archive.palettedImageNames = new String[archive.readInt(input)];
        for (int entry = 0; entry < archive.palettedImageNames.length; entry++) {
            archive.palettedImageNames[entry] = archive.readString(input);
        }
    }

    /**
     * Read the puzzle-screen layout into the static tables of
     * {@link PuzzleScene}.
     *
     * Only layout mode 1 has data. Other modes are stored but keep the
     * previous tables.
     */
    private static void readLayout(PuzzleArchive archive, DataInputStream input) throws IOException {
        archive.readInt(input);
        PuzzleScene.layoutMode = archive.readInt(input);
        if (PuzzleScene.layoutMode != 1) {
            return;
        }

        PuzzleScene.puzzleWidth = archive.readInt(input);
        PuzzleScene.puzzleHeight = archive.readInt(input);
        for (int entry = 0; entry < PuzzleScene.labelPositions.length; entry++) {
            PuzzleScene.labelPositions[entry][0] = archive.readInt(input);
            PuzzleScene.labelPositions[entry][1] = archive.readInt(input);
        }

        for (int entry = 0; entry < PuzzleScene.digitFonts.length; entry++) {
            PuzzleScene.digitFonts[entry][0] = archive.readInt(input);
            PuzzleScene.digitFonts[entry][1] = archive.readInt(input);
            PuzzleScene.digitFonts[entry][2] = archive.readInt(input);
            PuzzleScene.digitFonts[entry][3] = archive.readInt(input);
        }

        for (int entry = 0; entry < PuzzleScene.hintLayout.length; entry++) {
            PuzzleScene.hintLayout[entry] = archive.readInt(input);
        }

        for (int entry = 0; entry < PuzzleScene.unusedLayoutValues.length; entry++) {
            PuzzleScene.unusedLayoutValues[entry] = archive.readInt(input);
        }
    }

    /**
     * Read a "nazoanime" object: image pages at one position. Its image
     * indices refer only to this archive.
     */
    private static void readImagePages(PuzzleArchive archive, SceneGraph graph, DataInputStream input)
        throws IOException {
        archive.readInt(input);
        int x = archive.readInt(input);
        int y = archive.readInt(input);
        int axis = archive.readInt(input);
        int count = archive.readInt(input);
        int[] imageIndices = archive.readInts(input, count);
        PuzzleItemGroup group = new PuzzleItemGroup();
        group.init(graph, "cmd nazoanime", PuzzleItemGroup.KIND_IMAGE_PAGES, null);

        Image[] images = new Image[count];
        for (int image = 0; image < count; image++) {
            images[image] = archive.imageAt(imageIndices[image]);
        }

        group.addImagePages(images, x, y, axis);
        archive.addObject(group);
    }

    /**
     * Read an "anime" object: a position and parallel arrays of image
     * indices, frame durations and fade modes.
     */
    private static void readAnimation(PuzzleArchive archive, SceneGraph graph, DataInputStream input)
        throws IOException {
        PuzzleItemGroup group = new PuzzleItemGroup();
        archive.readInt(input);
        group.init(graph, "cmd anime", PuzzleItemGroup.KIND_ANIMATION, null);
        int x = archive.readInt(input);
        int y = archive.readInt(input);
        int count = archive.readInt(input);
        int[] imageIndices = archive.readInts(input, count);
        int[] frameDurations = archive.readInts(input, count);
        int[] fadeModes = archive.readInts(input, count);

        for (int frame = 0; frame < count; frame++) {
            Image image = resolveImage(archive, imageIndices[frame], SHARED_ANIMATION_IMAGES);
            System.out.print("anime " + frame + " ");
            group.addAnimationFrame(image, frameDurations[frame], fadeModes[frame], x, y);
        }

        group.hide();
        archive.addObject(group);
    }

    /**
     * Read a "button" object.
     *
     * The record count includes the header record. A background index of
     * -1 leaves the container without an image.
     */
    private static void readButtons(PuzzleArchive archive, SceneGraph graph, DataInputStream input)
        throws IOException {
        PuzzleItemGroup group = new PuzzleItemGroup();
        int recordCount = archive.readInt(input);
        int backgroundIndex = archive.readInt(input);
        if (backgroundIndex == -1) {
            group.init(graph, "SCRIPT_CMD_AddTracePoint", PuzzleItemGroup.KIND_BUTTONS, null);
        } else {
            Image background = archive.imageAt(backgroundIndex);
            group.init(graph, "SCRIPT_CMD_AddTracePoint", PuzzleItemGroup.KIND_BUTTONS, background);
        }

        group.chosenButtonShift = archive.readInt(input);
        for (int record = 1; record < recordCount; record++) {
            readButton(archive, group, input);
        }

        group.hide();
        archive.addObject(group);
    }

    /**
     * Read one button: three image indices, the image position, the cursor
     * flip mode and position, the menu row and column and the result.
     */
    private static void readButton(PuzzleArchive archive, PuzzleItemGroup group, DataInputStream input)
        throws IOException {
        int[] imageIndices = new int[3];
        imageIndices[0] = archive.readInt(input);
        imageIndices[1] = archive.readInt(input);
        imageIndices[2] = archive.readInt(input);
        int imageX = archive.readInt(input);
        int imageY = archive.readInt(input);
        int cursorFlipMode = archive.readInt(input);
        int cursorX = archive.readInt(input);
        int cursorY = archive.readInt(input);
        int row = archive.readInt(input);
        int column = archive.readInt(input);
        String result = archive.readString(input);

        Image[] images = new Image[3];
        for (int image = 0; image < 3; image++) {
            images[image] = resolveImage(archive, imageIndices[image], SHARED_BUTTON_IMAGES);
        }

        ButtonLayout layout = new ButtonLayout(cursorFlipMode, cursorX, cursorY, column, row, result);
        group.addButton(images, imageX, imageY, layout);
    }

    /**
     * Return the image for an index in this archive.
     *
     * -1 means no image. -2, -3 and -4 select the first, second and third
     * shared image listed in the common archive's ints from
     * {@code firstSharedSlot}. A shared index in the common file itself
     * throws. The common archive is still null while that file loads.
     */
    private static Image resolveImage(PuzzleArchive archive, int imageIndex, int firstSharedSlot) {
        switch (imageIndex) {
            case -4:
                return sharedImage(firstSharedSlot + 2);
            case -3:
                return sharedImage(firstSharedSlot + 1);
            case -2:
                return sharedImage(firstSharedSlot);
            case -1:
                return null;
            default:
                return archive.imageAt(imageIndex);
        }
    }

    private static Image sharedImage(int slot) {
        PuzzleArchive common = PuzzleArchive.loadingCommonArchive;
        return common.imageAt(common.intValues[slot]);
    }
}
