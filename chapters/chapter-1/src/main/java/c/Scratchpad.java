package c;

import java.io.InputStream;
import java.io.OutputStream;
import javax.microedition.io.Connector;

/** Read and write the packed save file exposed as DoJa scratchpad zero. */
public final class Scratchpad {
    private Scratchpad() {
    }

    /**
     * Read {@code length} bytes from byte {@code offset} of the save file.
     *
     * Return null when the stream cannot be opened or read. A short read
     * leaves the remaining bytes zero.
     */
    public static byte[] read(int offset, int length) {
        byte[] bytes = new byte[length];
        try (InputStream stream = Connector.openInputStream("scratchpad:///0;pos=" + offset)) {
            // Retain the original single read. Unfilled bytes remain zero.
            stream.read(bytes);
            return bytes;
        } catch (Exception error) {
            return null;
        }
    }

    /** Replace bytes from byte {@code offset}. Return false on failure. */
    public static boolean write(int offset, byte[] bytes) {
        try (OutputStream stream = Connector.openOutputStream("scratchpad:///0;pos=" + offset)) {
            stream.write(bytes);
            return true;
        } catch (Exception error) {
            return false;
        }
    }

    /** Replace one saved byte. Return false when the write fails. */
    public static boolean writeByte(int offset, byte value) {
        return write(offset, new byte[]{value});
    }
}
