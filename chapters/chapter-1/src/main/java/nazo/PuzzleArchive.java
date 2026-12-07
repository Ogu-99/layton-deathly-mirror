package nazo;

import c.GameScene;
import c.SceneGraph;
import com.nttdocomo.ui.Image;
import com.nttdocomo.ui.MediaSound;
import com.nttdocomo.ui.PalettedImage;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import scene.ArrangementAnswerScene;
import scene.ChoiceAnswerScene;
import scene.LineAnswerScene;
import scene.PuzzleScene;
import scene.SwitchAnswerScene;
import scene.TypedAnswerScene;

/**
 * A parsed puzzle data file such as {@code nazo.dat} or {@code 001.dat}.
 *
 * The file is a sequence of sections. Each section has a three-letter ASCII
 * tag and a signed 32-bit little-endian byte length. "res" holds named
 * resources, "obj" holds puzzle objects and "ary" holds one typed array.
 * Strings are a 16-bit little-endian byte length followed by Shift-JIS bytes.
 */
public final class PuzzleArchive {
    /**
     * An unrecognized object came before any answer object. Scene creation
     * then fails.
     */
    static final int UNKNOWN_ANSWER = 0;
    static final int CHOICE_ANSWER = 1;
    static final int SWITCH_ANSWER = 2;
    static final int ARRANGEMENT_ANSWER = 3;
    static final int LINE_ANSWER = 4;
    static final int TYPED_ANSWER = 5;

    /**
     * Common archive that puzzle objects borrow images from while loading.
     * Null outside {@link #loadPuzzleScene} and while the common file loads.
     */
    static PuzzleArchive loadingCommonArchive;

    /**
     * Bytes left in the current section. Every int, short and string read
     * subtracts from it. Raw resource and byte-array reads do not.
     */
    int sectionBytesRemaining = 0;
    /** Next resource slot to fill. Failed resources do not use a slot. */
    int nextResourceSlot;
    /**
     * Loaded images, sounds and data bytes by slot. Skipped judgment
     * resources and unfilled slots at the end are null.
     */
    Object[] resources;
    String[] resourceNames;
    public int objectCount;
    /** Parsed objects in file order, or null if the file has no objects. */
    public Object[] objects = null;
    /** The int array. A puzzle stores its number at index 0. */
    public int[] intValues = null;
    public short[] shortValues = null;
    public byte[] byteValues = null;
    /** Up to 100 strings such as the puzzle title, question and hints. */
    public String[] stringValues = null;
    /** Image names that load as paletted images. Set by a "pimg" object. */
    String[] palettedImageNames = null;
    /** Answer type such as {@code CHOICE_ANSWER}, or -1 before one is read. */
    public int answerType = -1;

    private PuzzleArchive() {
    }

    void addObject(Object object) {
        objects[objectCount] = object;
        objectCount++;
    }

    /**
     * Dispose the archive's images and sounds and drop its data.
     *
     * Resources are found by name. That lookup can pick the wrong slot after
     * a resource that filled no slot. Objects are dropped without release.
     */
    public void release() {
        if (resourceNames != null) {
            for (int entry = 0; entry < resourceNames.length; entry++) {
                disposeResource(resourceNames[entry]);
            }

            resourceNames = null;
        }

        resources = null;
        intValues = null;
        shortValues = null;
        byteValues = null;
        stringValues = null;
        palettedImageNames = null;

        for (int object = 0; object < objectCount; object++) {
            // getName never returns this descriptor-style name. Groups are
            // therefore never released here. A null object still throws.
            if (objects[object].getClass().getName().equals("Lnazo.oObjectItem")) {
                ((PuzzleItemGroup)objects[object]).release();
            }
        }

        objects = null;
    }

    private void disposeResource(String name) {
        if (name.indexOf(".gif") != -1 || name.indexOf(".jpg") != -1) {
            Image image = findImage(name);
            if (image != null) {
                image.dispose();
            }
        } else if (name.indexOf(".mld") != -1) {
            MediaSound sound = findSound(name);
            if (sound != null) {
                sound.dispose();
            }
        } else if (name.indexOf(".dat") != -1) {
            // Data needs no disposal. The lookup keeps the original's cast.
            findData(name);
        }
    }

    /**
     * Parse a common and a puzzle file and create the puzzle's answer scene.
     *
     * The puzzle's int at index 1 selects the judgment set. Judgment
     * resources of the other set load as null slots. A common file that
     * fails to parse is ignored. Return null if the puzzle file fails to
     * parse. A puzzle file without an int at index 1 throws an exception.
     * An unknown answer type throws a NullPointerException.
     *
     * @param returnMode chooses the scene after the puzzle closes. 1 and 2
     *     queue no scene at that point. Other values return to the event scene.
     */
    public static GameScene loadPuzzleScene(SceneGraph graph, byte[] commonData, byte[] puzzleData, int returnMode) {
        PuzzleArchive common = new PuzzleArchive();
        PuzzleArchive puzzle = new PuzzleArchive();
        puzzle.readIntValues(puzzleData);
        PuzzleResourceReader.unusedJudgmentSet = 1 - puzzle.intValues[1];
        common.load(graph, commonData);
        loadingCommonArchive = common;

        PuzzleScene scene = null;
        if (puzzle.load(graph, puzzleData)) {
            scene = createAnswerScene(puzzle.answerType);
            scene.setPuzzleArchives(common, puzzle, returnMode);
        }

        loadingCommonArchive = null;
        return scene;
    }

    /** Return the scene for an answer type, or null for an unknown type. */
    private static PuzzleScene createAnswerScene(int answerType) {
        switch (answerType) {
            case CHOICE_ANSWER:
                return ChoiceAnswerScene.getInstance();
            case SWITCH_ANSWER:
                return SwitchAnswerScene.create();
            case ARRANGEMENT_ANSWER:
                return ArrangementAnswerScene.create();
            case LINE_ANSWER:
                return LineAnswerScene.create();
            case TYPED_ANSWER:
                return TypedAnswerScene.create();
            default:
                return null;
        }
    }

    /**
     * Read count ints. A failed read stops early and leaves the remaining
     * values zero.
     */
    int[] readInts(InputStream input, int count) {
        int[] values = new int[count];

        try {
            for (int value = 0; value < count; value++) {
                values[value] = readInt(input);
            }
        } catch (Exception failure) {
            // The original returns the partly filled array.
        }

        return values;
    }

    /**
     * Return the resource stored at the slot of the first entry with this
     * name, or null if no entry matches.
     *
     * The entry index is used as the slot index. An earlier resource that
     * filled no slot shifts the later slots. The lookup then returns another
     * resource or an unfilled null slot. A resource of another type makes
     * the caller's cast throw.
     */
    private Object findResource(String name) {
        for (int entry = 0; entry < resourceNames.length; entry++) {
            if (resourceNames[entry].equals(name)) {
                return resources[entry];
            }
        }

        return null;
    }

    /** Return the resource in a slot, or null for an index out of range. */
    private Object resourceAt(int index) {
        return index >= 0 && index < resources.length ? resources[index] : null;
    }

    private Image findImage(String name) {
        return (Image)findResource(name);
    }

    public Image imageAt(int index) {
        return (Image)resourceAt(index);
    }

    public MediaSound soundAt(int index) {
        return (MediaSound)resourceAt(index);
    }

    private MediaSound findSound(String name) {
        return (MediaSound)findResource(name);
    }

    private byte[] findData(String name) {
        return (byte[])findResource(name);
    }

    public PalettedImage palettedImageAt(int index) {
        return (PalettedImage)resourceAt(index);
    }

    /** Parse every section of a file. Return false if parsing fails. */
    private boolean load(SceneGraph graph, byte[] data) {
        if (data == null) {
            return false;
        }

        DataInputStream input = new DataInputStream(new ByteArrayInputStream(data));
        try {
            while (input.available() > 0) {
                String tag = readTag(input);
                sectionBytesRemaining = readInt(input);
                if (tag.equals("res")) {
                    PuzzleResourceReader.readSection(this, input);
                } else if (tag.equals("obj")) {
                    PuzzleObjectReader.readSection(this, graph, input);
                } else if (tag.equals("ary")) {
                    readArraySection(input);
                } else {
                    input.skipBytes(sectionBytesRemaining);
                }
            }
        } catch (Exception failure) {
            return false;
        }

        return true;
    }

    /**
     * Parse only the int arrays of a file. Return false if parsing fails.
     *
     * This gives the judgment set before the common file is loaded.
     */
    private boolean readIntValues(byte[] data) {
        if (data == null) {
            return false;
        }

        DataInputStream input = new DataInputStream(new ByteArrayInputStream(data));
        try {
            while (input.available() > 0) {
                String tag = readTag(input);
                sectionBytesRemaining = readInt(input);
                if (tag.equals("ary")) {
                    if (readString(input).equals("int")) {
                        readIntArray(input);
                    }
                }

                input.skipBytes(sectionBytesRemaining);
            }
        } catch (Exception failure) {
            return false;
        }

        return true;
    }

    private static String readTag(DataInputStream input) throws IOException {
        // Java bytes are signed. The tags are ASCII, so the cast is harmless.
        char first = (char)input.readByte();
        char second = (char)input.readByte();
        char third = (char)input.readByte();
        return new String(new char[]{first, second, third});
    }

    /**
     * Read the body of an "ary" section. It starts with a type name string.
     *
     * Int, short and string arrays read until the section is used up. More
     * than 100 strings throw an exception.
     * Byte arrays do not count their bytes. The final skip therefore jumps
     * the same number of bytes past the section end.
     */
    private void readArraySection(DataInputStream input) throws IOException {
        String type = readString(input);
        if (type.equals("int")) {
            readIntArray(input);
        } else if (type.equals("short")) {
            shortValues = new short[sectionBytesRemaining / 2];
            for (int value = 0; sectionBytesRemaining > 0; value++) {
                shortValues[value] = readShort(input);
            }
        } else if (type.equals("byte")) {
            byteValues = new byte[sectionBytesRemaining];
            input.read(byteValues);
        } else if (type.equals("str")) {
            stringValues = new String[100];
            for (int value = 0; sectionBytesRemaining > 0; value++) {
                stringValues[value] = readString(input);
            }
        }

        input.skipBytes(sectionBytesRemaining);
    }

    private void readIntArray(InputStream input) throws IOException {
        intValues = new int[sectionBytesRemaining / 4];
        for (int value = 0; sectionBytesRemaining > 0; value++) {
            intValues[value] = readInt(input);
        }
    }

    /**
     * Read a signed 32-bit little-endian int and count its four bytes.
     *
     * End of stream is not detected. Missing bytes read as -1 and corrupt
     * the value.
     */
    public int readInt(InputStream input) throws IOException {
        int value = input.read() | input.read() << 8 | input.read() << 16 | input.read() << 24;
        sectionBytesRemaining -= 4;
        return value;
    }

    private short readShort(InputStream input) throws IOException {
        short value = (short)(input.read() | input.read() << 8);
        sectionBytesRemaining -= 2;
        return value;
    }

    /**
     * Read a string with a 16-bit length prefix and count its bytes.
     *
     * The bytes are decoded as Shift-JIS. A short read is not detected.
     */
    public String readString(DataInputStream input) throws IOException {
        short length = readShort(input);
        byte[] bytes = new byte[length];
        input.read(bytes);
        sectionBytesRemaining -= length;
        return new String(bytes, "sjis");
    }
}
