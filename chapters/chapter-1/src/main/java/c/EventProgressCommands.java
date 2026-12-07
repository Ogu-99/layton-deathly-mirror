package c;

import data.GameState;

/**
 * Script commands that change story, event, puzzle and memo progress.
 *
 * Most of them also store their first operand in
 * {@link EventScript#targetId}. Occur, Achieve and setRiddle only store
 * operands. Chapter 1 has no code that reacts to those three.
 */
final class EventProgressCommands {
    private EventProgressCommands() {
    }

    /**
     * Run a progress command. Return false if the opcode is not a progress
     * command.
     */
    static boolean execute(EventScript script, ScriptCursor in, GameCanvas game) {
        GameState state = game.gameState;
        switch (script.opcode) {
            case "sendNazoba":
                in.skipPayloadLength();
                return true;
            case "updateMemo":
                in.skipPayloadLength();
                state.advanceMemoUpdateCount();
                return true;
            case "CQuestion":
                state.setCurrentPuzzleId(readTarget(script, in));
                return true;
            case "CEvent":
                in.skipPayloadLength();
                script.targetId = in.readShort();
                state.setCurrentEventId(script.targetId);
                return true;
            case "setEVState":
                in.skipPayloadLength();
                state.addEventFlags(state.getCurrentEventId(), in.readUnsignedByte());
                return true;
            case "GameMode":
                state.setGameMode(readTarget(script, in));
                return true;
            case "addMemo":
                in.skipPayloadLength();
                script.targetId = in.readByte();
                game.saveData.advanceMemoProgress(script.targetId, 1, game);
                return true;
            case "comMove":
                game.saveData.setRoomId(readTarget(script, in));
                return true;
            case "setStory":
                state.setStoryStage(readTarget(script, in));
                return true;
            case "setBitFlg":
                state.setStoryFlag(readTarget(script, in));
                return true;
            case "offBitFlg":
                state.setStoryFlag(readTarget(script, in), false);
                return true;
            case "setItemFlg":
                // The item ID is read before the value.
                state.setItemFlag(readTarget(script, in), in.readUnsignedByte());
                return true;
            case "setRiddle":
                readTarget(script, in);

                // The second byte is read and ignored.
                in.readUnsignedByte();
                return true;
            case "Occur":
            case "Achieve":
                readTarget(script, in);
                return true;
            case "SolMystery":
                readSolMystery(script, in);
                return true;
            default:
                return false;
        }
    }

    /**
     * Skip the payload length and store the first unsigned byte as the
     * target ID. Return that ID.
     */
    private static int readTarget(EventScript script, ScriptCursor in) {
        in.skipPayloadLength();
        script.targetId = in.readUnsignedByte();
        return script.targetId;
    }

    /** Store the listed values minus one. An empty list keeps the old array. */
    private static void readSolMystery(EventScript script, ScriptCursor in) {
        in.skipPayloadLength();
        int count = in.readUnsignedByte();
        if (count <= 0) {
            return;
        }

        script.solMysteryValues = new int[count];
        for (int i = 0; i < count; i++) {
            script.solMysteryValues[i] = in.readUnsignedByte() - 1;
        }
    }
}
