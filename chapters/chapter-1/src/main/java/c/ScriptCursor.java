package c;

/**
 * Read position within one event or room script.
 *
 * The single-value reads advance the position before the array access. A
 * read past the end therefore throws after moving the position. The
 * interpreter relies on that order when a failed command still reports how
 * far it read. {@link #readBytes} and {@link #readString} throw without
 * moving the position.
 */
final class ScriptCursor {
    /** Length in bytes of the space-padded opcode name. */
    static final int OPCODE_BYTES = 10;

    private final byte[] script;
    int position;

    ScriptCursor(byte[] script, int position) {
        this.script = script;
        this.position = position;
    }

    /**
     * Read the opcode name at a command start without moving a cursor.
     *
     * The name uses the platform charset and loses its padding spaces.
     */
    static String readOpcode(byte[] script, int offset) {
        byte[] name = new byte[OPCODE_BYTES];
        for (int i = 0; i < OPCODE_BYTES; i++) {
            name[i] = script[offset + i];
        }

        return new String(name).trim();
    }

    /** Skip the payload length. Commands read their fixed layout instead. */
    void skipPayloadLength() {
        position += 2;
    }

    /** Read a signed byte. */
    int readByte() {
        return script[position++];
    }

    /** Read an unsigned byte. */
    int readUnsignedByte() {
        return script[position++] & 0xFF;
    }

    /** Read a signed little-endian 16-bit value. */
    int readShort() {
        int low = script[position++];
        int high = script[position++];
        return (short)(low & 0xFF | high << 8 & 0xFFFF);
    }

    /** Read an unsigned little-endian 16-bit value. */
    int readUnsignedShort() {
        int low = script[position++];
        int high = script[position++];
        return low & 0xFF | high << 8 & 0xFFFF;
    }

    /**
     * Copy the next bytes into a new array.
     *
     * @throws NegativeArraySizeException if the length is negative
     * @throws ArrayIndexOutOfBoundsException if fewer bytes remain
     */
    byte[] readBytes(int length) {
        byte[] bytes = new byte[length];
        System.arraycopy(script, position, bytes, 0, length);
        position += length;

        return bytes;
    }

    /**
     * Read text of the given byte length in the platform charset.
     *
     * The game text is Windows-31J. The host must start with
     * {@code -Dfile.encoding=windows-31j} for it to decode correctly.
     */
    String readString(int length) {
        return new String(readBytes(length));
    }
}
