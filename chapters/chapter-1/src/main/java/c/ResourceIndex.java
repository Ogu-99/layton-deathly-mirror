package c;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** Names and byte offsets from one packed archive's 0.dat index. */
final class ResourceIndex {
    private final String[] names;
    private final int[] offsets;

    private ResourceIndex(String[] names, int[] offsets) {
        this.names = names;
        this.offsets = offsets;
    }

    /**
     * Parse a count line followed by {@code name,offset} lines in file order.
     *
     * Offsets are byte positions in 1.dat. They may repeat for empty
     * entries but must not decrease. The last comma ends the name.
     * The shipped indexes use ASCII names and CRLF line endings.
     *
     * @throws IOException if the count, a line or an offset is invalid
     */
    static ResourceIndex parse(byte[] bytes) throws IOException {
        String[] lines = new String(bytes, StandardCharsets.US_ASCII).split("\r?\n");
        if (lines.length == 0) {
            throw new IOException("The resource index is empty.");
        }

        try {
            int count = Integer.parseInt(lines[0]);
            if (count < 0 || count != lines.length - 1) {
                throw new IOException("The resource count does not match the index.");
            }

            String[] names = new String[count];
            int[] offsets = new int[count];
            for (int index = 0; index < count; index++) {
                int comma = lines[index + 1].lastIndexOf(',');
                if (comma <= 0) {
                    throw new IOException("A resource index entry has no name or offset.");
                }

                names[index] = lines[index + 1].substring(0, comma);
                offsets[index] = Integer.parseInt(lines[index + 1].substring(comma + 1));
                if (offsets[index] < 0 || index > 0 && offsets[index] < offsets[index - 1]) {
                    throw new IOException("Resource offsets are not in file order.");
                }
            }

            return new ResourceIndex(names, offsets);
        } catch (NumberFormatException error) {
            throw new IOException("The resource index contains an invalid number.", error);
        }
    }

    int size() {
        return names.length;
    }

    String nameAt(int index) {
        return names[index];
    }

    /** Return the first matching entry index, or -1 if the name is absent. */
    int find(String name) {
        for (int index = 0; index < names.length; index++) {
            if (names[index].equals(name)) {
                return index;
            }
        }

        return -1;
    }

    /**
     * Copy an entry's bytes out of the packed 1.dat contents.
     *
     * An entry ends where the next entry starts. The last entry runs to the
     * end of the archive.
     *
     * @throws IOException if the entry lies outside the archive bytes
     */
    byte[] extract(byte[] archive, int index) throws IOException {
        int start = offsets[index];
        int end = index + 1 < offsets.length ? offsets[index + 1] : archive.length;
        if (start > archive.length || end > archive.length || end < start) {
            throw new IOException("A resource extends beyond the packed archive.");
        }

        return Arrays.copyOfRange(archive, start, end);
    }
}
