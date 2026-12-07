package c;

import data.GameState;

/**
 * Room-building commands that fill the live room tables in GameState.
 *
 * These commands take effect as soon as they run. RoomScene runs the whole
 * room script in one call when a room opens. Each method reads the payload
 * after the skipped length field.
 */
final class RoomScriptCommands {
    /** The addEvent kind whose payload adds two phone-action bytes. */
    private static final int DEVICE_ACTION_KIND = 4;

    private RoomScriptCommands() {
    }

    /**
     * Run a room command. Return false if the opcode is not a room command.
     */
    static boolean execute(EventScript script, ScriptCursor in, GameState state) {
        switch (script.opcode) {
            case "addExit":
                addExit(script, in, state);
                return true;
            case "addPot":
                addPot(script, in, state);
                return true;
            case "addEvent":
                addEvent(script, in, state);
                return true;
            case "Return":
                addReturn(in, state);
                return true;
            case "addBG":
                // The target ID indexes the names from the latest LoadData.
                in.skipPayloadLength();
                script.targetId = in.readUnsignedByte();
                state.room.setBackground(script.dataResourceNames[script.targetId]);
                return true;
            case "setBGFlip":
                in.skipPayloadLength();
                state.room.toggleBackgroundFlip();
                return true;
            case "addBGObj":
                in.skipPayloadLength();
                script.targetId = in.readByte();
                script.x = in.readShort();
                script.y = in.readShort();
                state.room.addObject(script.targetId, script.x, script.y);
                return true;
            case "setObjFlip":
                in.skipPayloadLength();
                script.targetId = in.readByte();
                state.room.toggleObjectFlip(script.targetId);
                return true;
            default:
                return false;
        }
    }

    /**
     * Add an exit. The target ID is the destination room.
     *
     * The last payload byte is the arrow sprite type. The upstream parser
     * calls it RoomId, but the decoded scripts use 6 for the back arrow.
     */
    private static void addExit(EventScript script, ScriptCursor in, GameState state) {
        in.skipPayloadLength();
        script.targetId = in.readByte();
        int column = in.readByte();
        int row = in.readByte();
        script.x = in.readShort();
        script.y = in.readShort();
        int arrowType = in.readByte();
        state.exits.add(script.targetId, column, row, script.x, script.y, arrowType);
    }

    /**
     * Add a pot and the interaction that opens it.
     *
     * Pot states 0 and 1 add interaction kinds 100 and 101. Other states add
     * a slot of kind -1 with no event that still occupies a navigation cell.
     */
    private static void addPot(EventScript script, ScriptCursor in, GameState state) {
        in.skipPayloadLength();
        script.targetId = in.readByte();
        int column = in.readByte();
        int row = in.readByte();
        script.x = in.readShort();
        script.y = in.readShort();
        int potState = in.readByte();
        state.room.addPot(script.targetId, column, row, script.x, script.y, potState);
        if (potState == 0) {
            state.interactions.add(100, script.targetId, column, row, script.x, script.y, 0);
        } else if (potState == 1) {
            state.interactions.add(101, script.targetId, column, row, script.x, script.y, 0);
        } else {
            state.interactions.add(-1, -1, column, row, script.x, script.y, -1);
        }
    }

    /** Add an interaction with its caption. The target ID is the event ID. */
    private static void addEvent(EventScript script, ScriptCursor in, GameState state) {
        in.skipPayloadLength();
        int kind = in.readByte();
        script.targetId = in.readShort();
        int column = in.readByte();
        int row = in.readByte();
        script.x = in.readShort();
        script.y = in.readShort();
        int captionBytes = in.readShort();
        String caption = in.readString(captionBytes);

        // addCaption returns a one-based index. Interactions store zero-based.
        int captionIndex = state.interactions.addCaption(caption) - 1;
        if (kind != DEVICE_ACTION_KIND) {
            state.interactions.add(kind, script.targetId, column, row, script.x, script.y, captionIndex);
            return;
        }

        int unusedByte = in.readByte();
        int deviceActionMode = in.readByte();
        state.interactions.addWithDeviceAction(
            kind,
            script.targetId,
            column,
            row,
            script.x,
            script.y,
            captionIndex,
            unusedByte,
            deviceActionMode
        );
    }

    /**
     * Add the navigation cell of the return button.
     *
     * The pixel position is fixed at x 254 and y 217. The payload gives only
     * the column and row.
     */
    private static void addReturn(ScriptCursor in, GameState state) {
        in.skipPayloadLength();
        int column = in.readByte();
        int row = in.readByte();
        state.interactions.add(-1, -1, column, row, 254, 217, -1);
    }
}
