package c;

import com.nttdocomo.ui.Image;
import com.nttdocomo.ui.MediaImage;
import com.nttdocomo.ui.MediaManager;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.InputStream;

/**
 * Images and animation tables loaded from a packed sprite resource.
 *
 * The resource is a series of sections. Each has a three-letter tag and a
 * packed number for its byte length. The "res" section holds the embedded
 * images. The "obj" section holds a "parts" table and "animation" tables.
 * Other sections are skipped.
 *
 * A packed number is a four-byte field read in {@link #bigEndian} order.
 * Only its low 16 bits are kept as a signed value. Strings have a two-byte
 * length followed by Shift_JIS bytes.
 *
 * Sprites share this bundle's images. Dispose the bundle only after its
 * sprites have left the scene.
 */
public final class SpriteBundle {
    private SpriteParts parts;
    private SpriteAnimations[] animations;

    /**
     * Bytes left in the current section as the reader counts them.
     *
     * The obj loop ends when this reaches zero. The res reader does not
     * subtract image payload sizes. That reader does not need the count.
     */
    public int remainingSectionBytes;

    /**
     * Byte order for packed numbers and string lengths.
     *
     * Chapter 1 uses little-endian data. Nothing sets this flag.
     */
    public static boolean bigEndian = false;

    private SpriteBundle() {
    }

    /**
     * Decode a bundle from its resource bytes.
     *
     * Return null if the bytes are null or the bundle cannot be parsed or its
     * images cannot load. Anything attached before the failure is disposed.
     */
    public static SpriteBundle parse(byte[] bytes) {
        SpriteBundle bundle = new SpriteBundle();
        if (!bundle.readBundle(bytes)) {
            bundle.dispose();
            return null;
        }

        return bundle;
    }

    private boolean readBundle(byte[] bytes) {
        remainingSectionBytes = 0;
        animations = new SpriteAnimations[32];
        if (bytes == null) {
            return false;
        }

        try (DataInputStream input = new DataInputStream(new ByteArrayInputStream(bytes))) {
            int animationCount = 0;
            Image[] images = null;
            while (input.available() > 0) {
                String tag = String.valueOf((char)input.readByte())
                    .concat(String.valueOf((char)input.readByte()))
                    .concat(String.valueOf((char)input.readByte()));
                remainingSectionBytes = readPackedNumber(input);
                if (tag.equals("res")) {
                    images = readImages(input);
                } else if (tag.equals("obj")) {
                    animationCount = readObjects(input, images, animationCount);
                } else {
                    input.skipBytes(remainingSectionBytes);
                }
            }
        } catch (Exception failure) {
            // The parse method disposes whatever was attached before failure.
            return false;
        }

        return true;
    }

    private Image[] readImages(DataInputStream input) throws Exception {
        int count = readPackedNumber(input);
        Image[] images = new Image[count];
        for (int index = 0; index < count; index++) {
            // The table is positional. Embedded filenames do not select parts.
            readString(input);
            byte[] bytes = new byte[readPackedNumber(input)];
            input.read(bytes);
            MediaImage media = MediaManager.getImage(bytes);
            media.use();
            images[index] = media.getImage();
        }

        return images;
    }

    private int readObjects(DataInputStream input, Image[] images, int animationCount) throws Exception {
        while (remainingSectionBytes > 0) {
            String objectType = readString(input);
            if (objectType.equals("parts")) {
                int count = readPackedNumber(input);
                int[][] regions = new int[count][5];
                for (int part = 0; part < count; part++) {
                    for (int column = 0; column < 5; column++) {
                        regions[part][column] = readPackedNumber(input);
                    }
                }

                parts = SpriteParts.create(images, regions);
            } else if (objectType.equals("animation")) {
                animations[animationCount] = SpriteAnimations.create(readFrames(input), parts);
                animationCount++;
            }
        }

        return animationCount;
    }

    private int[][][] readFrames(DataInputStream input) throws Exception {
        int[][][] frames = new int[readPackedNumber(input)][][];
        for (int animation = 0; animation < frames.length; animation++) {
            frames[animation] = new int[readPackedNumber(input)][];
            for (int frame = 0; frame < frames[animation].length; frame++) {
                int partCount = readPackedNumber(input);
                int[] values = new int[partCount * 3 + 1];
                frames[animation][frame] = values;
                for (int part = 0; part < partCount; part++) {
                    for (int column = 0; column < 3; column++) {
                        values[part * 3 + column] = readPackedNumber(input);
                    }
                }

                // Each frame ends with its timing threshold after the triples.
                values[partCount * 3] = readPackedNumber(input);
            }
        }

        return frames;
    }

    /**
     * Create independent playback state for a stored animation object.
     *
     * The index is the order of "animation" tables in the resource. An index
     * without a stored table throws a runtime exception.
     */
    public AnimatedSprite createSprite(int objectIndex) {
        return AnimatedSprite.create(animations[objectIndex]);
    }

    /** Dispose the shared images and release the animation tables. */
    public void dispose() {
        if (parts != null) {
            parts.dispose();
        }

        if (animations != null) {
            for (int index = 0; index < animations.length; index++) {
                if (animations[index] != null) {
                    animations[index].release();
                    animations[index] = null;
                }
            }
        }

        parts = null;
        animations = null;
    }

    private int readPackedNumber(InputStream input) throws Exception {
        // The original reads four bytes but retains a signed 16-bit value.
        // Widening this to a full int changes lengths and negative offsets.
        short value;
        if (bigEndian) {
            value = (short)(input.read() << 24 | input.read() << 16 | input.read() << 8 | input.read());
        } else {
            value = (short)(input.read() | input.read() << 8 | input.read() << 16 | input.read() << 24);
        }

        remainingSectionBytes -= 4;
        return value;
    }

    private short readShort(InputStream input) throws Exception {
        short value;
        if (bigEndian) {
            value = (short)(input.read() << 8 | input.read());
        } else {
            value = (short)(input.read() | input.read() << 8);
        }

        remainingSectionBytes -= 2;
        return value;
    }

    private String readString(DataInputStream input) throws Exception {
        short length = readShort(input);
        byte[] bytes = new byte[length];
        input.read(bytes);
        remainingSectionBytes -= length;
        return new String(bytes, "sjis");
    }
}
