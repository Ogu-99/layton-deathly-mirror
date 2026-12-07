package data;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.Charset;
import java.util.Arrays;

/** The chapter's fixed save-slot layout, independent of storage and timers. */
final class SaveDataCodec {
    // Each slot holds 4096 bytes. The slots follow a ten-byte header that
    // all slots share.
    static final int SLOT_BYTES = 4096;
    static final int HEADER_BYTES = 10;
    private static final int NAME_BYTES = 16;
    private static final Charset NAME_CHARSET = Charset.forName("windows-31j");

    private SaveDataCodec() {
    }

    /**
     * Replace persisted fields from one complete slot.
     *
     * Play time and picarats are 32-bit little-endian values. Every other
     * value is one unsigned byte. Arrays are filled in place. An array
     * shared with the game state therefore changes there too. Puzzle column
     * nine and the timer state are not stored and keep their values.
     *
     * @throws IllegalArgumentException if the slot is not 4096 bytes long
     */
    static void decodeInto(SaveData save, byte[] bytes) {
        if (bytes.length != SLOT_BYTES) {
            throw new IllegalArgumentException("A save slot must contain 4096 bytes.");
        }

        ByteBuffer input = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        byte[] name = new byte[NAME_BYTES];
        input.get(name);
        save.playerName = new String(name, NAME_CHARSET).trim();
        save.playTimeMillis = input.getInt();
        save.picarats = input.getInt();
        save.hintCoins = unsignedByte(input);
        save.solvedPuzzleCount = unsignedByte(input);
        save.encounteredPuzzleCount = unsignedByte(input);
        save.roomId = unsignedByte(input);
        readBytes(input, save.memoProgress);
        for (int[] record : save.puzzleRecords) {
            for (int column = 0; column < 9; column++) {
                record[column] = unsignedByte(input);
            }
        }

        save.field_489 = unsignedByte(input);
        save.storyStage = unsignedByte(input);
        save.memoUpdateCount = unsignedByte(input);
        readBytes(input, save.storyFlagBytes);
        readBytes(input, save.itemFlags);
        readBytes(input, save.eventFlagBytes);
        readBytes(input, save.condition10FlagBytes);
        readBytes(input, save.puzzleFlagBytes);
        readBytes(input, save.puzzleRewardFlagBytes);
        save.storeroom.introPending = unsignedByte(input);
        save.storeroom.menuState = unsignedByte(input);
        for (int[] row : save.storeroom.cells) {
            readBytes(input, row);
        }
        readBytes(input, save.storeroom.parts);
        readBytes(input, save.storeroom.collectedParts);
        readBytes(input, save.storeroom.floorboardCells);
        save.storeroom.solvedState = unsignedByte(input);
    }

    /**
     * Encode progress into a new slot with zero-filled unused bytes.
     *
     * Names occupy sixteen space-padded Windows-31J bytes. Byte-sized fields
     * keep only their low eight bits.
     *
     * @throws IllegalArgumentException if the name needs more than 16 bytes
     */
    static byte[] encode(SaveData save) {
        byte[] name = save.playerName.getBytes(NAME_CHARSET);
        if (name.length > NAME_BYTES) {
            throw new IllegalArgumentException("The player name exceeds 16 encoded bytes.");
        }

        ByteBuffer output = ByteBuffer.allocate(SLOT_BYTES).order(ByteOrder.LITTLE_ENDIAN);
        Arrays.fill(output.array(), 0, NAME_BYTES, (byte) ' ');
        output.put(name);
        output.position(NAME_BYTES);
        output.putInt(save.playTimeMillis);
        output.putInt(save.picarats);
        output.put((byte) save.hintCoins);
        output.put((byte) save.solvedPuzzleCount);
        output.put((byte) save.encounteredPuzzleCount);
        output.put((byte) save.roomId);
        writeBytes(output, save.memoProgress);
        for (int[] record : save.puzzleRecords) {
            for (int column = 0; column < 9; column++) {
                output.put((byte) record[column]);
            }
        }

        output.put((byte) save.field_489);
        output.put((byte) save.storyStage);
        output.put((byte) save.memoUpdateCount);
        writeBytes(output, save.storyFlagBytes);
        writeBytes(output, save.itemFlags);
        writeBytes(output, save.eventFlagBytes);
        writeBytes(output, save.condition10FlagBytes);
        writeBytes(output, save.puzzleFlagBytes);
        writeBytes(output, save.puzzleRewardFlagBytes);
        output.put((byte) save.storeroom.introPending);
        output.put((byte) save.storeroom.menuState);
        for (int[] row : save.storeroom.cells) {
            writeBytes(output, row);
        }
        writeBytes(output, save.storeroom.parts);
        writeBytes(output, save.storeroom.collectedParts);
        writeBytes(output, save.storeroom.floorboardCells);
        output.put((byte) save.storeroom.solvedState);

        return output.array();
    }

    private static int unsignedByte(ByteBuffer input) {
        return input.get() & 0xff;
    }

    private static void readBytes(ByteBuffer input, int[] values) {
        for (int index = 0; index < values.length; index++) {
            values[index] = unsignedByte(input);
        }
    }

    private static void writeBytes(ByteBuffer output, int[] values) {
        for (int value : values) {
            output.put((byte) value);
        }
    }
}
