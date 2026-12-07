package c;

import data.GameState;
import data.SaveData;

/**
 * Decodes and runs commands from the chapter event and room scripts.
 *
 * A command is a ten-byte opcode name, a two-byte payload length and the
 * payload. Multi-byte values are little-endian. Each command reads its own
 * fixed layout. Only the code that skips branches and choice cases uses
 * the stored length.
 *
 * Room, progress and branch commands act at once. Presentation commands
 * only store their operands in the public fields. The event scene reads
 * those fields after each {@link #executeCommand} call according to
 * {@link #opcode}. A field keeps its value until another command
 * overwrites it.
 */
public final class EventScript {
    /**
     * One bit per branch ID, so IDs run from 0 to 255. A set bit means a
     * branch with that ID was already taken.
     */
    private final byte[] takenBranchBits = new byte[32];

    /**
     * Opcode name of the command just executed.
     *
     * Skipping a branch or a choice case also overwrites this name. It then
     * holds the command where skipping stopped, such as {@code endif} or
     * {@code endChoice}. EventCommands reacts to that name too.
     */
    public String opcode = "";

    /**
     * Game state and save data from the latest executeCommand call. The
     * branch conditions read both fields.
     */
    GameState gameState;
    SaveData saveData;

    /**
     * Main identifier or value operand of the latest command.
     *
     * It holds the character ID of sprite and dialogue commands, an index
     * into a resource list, a branch, room, event or puzzle ID, or a plain
     * value such as the game mode.
     */
    public int targetId = 0;

    /**
     * Pixel position from addExit, addPot, addEvent, addBGObj, AddSprite or
     * AddObject.
     */
    public int x = 0;
    public int y = 0;

    /** Animation index from AddObject, AddSprite, ChangeAni or ChangeLAni. */
    public int animationIndex = 0;

    /** Object index within a sprite bundle from AddObject or ObjFade. */
    public int objectIndex = 0;

    /** AnimatedSprite playback mode from AddObject: 0, 1 or 2. */
    public int playbackMode = 0;

    /** Fade, wait, shake or vibration length in game-loop updates. */
    public int frameCount = 0;

    /** Character IDs from PluralIn or PluralOut. */
    public int[] pluralTargetIds;

    /** InfoWindow kind. The detail value is in {@link #targetId}. */
    public int infoWindowKind = 0;

    /** TextWindow balloon tail: 0 or 1 selects a tail and 2 hides it. */
    public int speakerSide = 0;

    /** TextWindow markup text. */
    public String dialogueText;

    /** BGMask color and alpha, each from 0 to 255. */
    public int maskRed;
    public int maskGreen;
    public int maskBlue;
    public int maskAlpha;

    /** PlaySound, PlayRSound and StopSound channel. */
    public int audioChannel = 0;
    public String soundResourceName = "";
    public boolean restartSoundOnResume = false;

    /** External-storage file name from PlayMovie. */
    public String movieFileName = "";

    /** Resource names from LoadData. Other commands index this list. */
    public String[] dataResourceNames;

    /** Names from LoadBG. Chapter 1 code does not use them. */
    public String[] backgroundResourceNames;

    /** Character bundle names from LoadSP. Chapter 1 code does not use them. */
    public String[] spriteBundleNames;

    /**
     * Values from SolMystery minus one. Chapter 1 code does not use them.
     * The array is left unchanged when the command lists no values.
     */
    public int[] solMysteryValues;

    /** Option count from the latest Choice command. */
    public int choiceCount = 0;

    /** Prompt from Choice, or null after a choice block ends. */
    public String choicePrompt;
    public String[] choiceOptions;

    /**
     * One-based option number from the end of the Choice payload.
     *
     * With story flag 18 in a two-option menu, EventChoiceMenu colors the
     * other option green like an option already chosen. The narrative
     * meaning of this value is not established.
     */
    public int unmarkedChoiceOption;

    private int choiceStartOffset;
    private boolean caseMatched = false;

    /**
     * Set by EndScript. RoomScene clears it and then leaves the room to
     * start the event that CEvent selected.
     */
    public boolean ended = false;

    /** Run commands from the start until the script ends or EndScript runs. */
    public final void runToEnd(byte[] script, GameCanvas game) {
        int offset = 0;
        while (offset < script.length) {
            offset = this.executeCommand(script, offset, game);
            if (this.ended) {
                break;
            }
        }
    }

    /**
     * Execute the command at an offset and return the next command offset.
     *
     * The next offset is where the command stopped reading. It is not
     * recomputed from the payload length. A failure inside a command is
     * ignored and the offset is where the read failed. A truncated opcode
     * name still throws.
     */
    public final int executeCommand(byte[] script, int offset, GameCanvas game) {
        this.gameState = game.gameState;
        this.saveData = game.saveData;
        this.opcode = ScriptCursor.readOpcode(script, offset);
        ScriptCursor in = new ScriptCursor(script, offset + ScriptCursor.OPCODE_BYTES);

        try {
            if (!RoomScriptCommands.execute(this, in, game.gameState)
                && !this.executeFlowCommand(script, in, game)
                && !EventProgressCommands.execute(this, in, game)) {
                EventPresentationCommands.decode(this, in);
            }
        } catch (Exception failure) {
            // The original built the message "スクリプト展開失敗:" (script
            // expansion failed) with the command name and then discarded it.
        }

        return in.position;
    }

    /** Run a branch, choice or EndScript command. Return false otherwise. */
    private boolean executeFlowCommand(byte[] script, ScriptCursor in, GameCanvas game) {
        switch (this.opcode) {
            case "if":
                this.executeIf(script, in, false);
                return true;
            case "elseif":
                this.executeIf(script, in, true);
                return true;
            case "else":
                in.skipPayloadLength();
                this.targetId = in.readByte();
                if (this.isBranchTaken(this.targetId)) {
                    in.position = this.skipToBranch(script, in.position, this.targetId);
                }
                return true;
            case "endif":
                in.skipPayloadLength();
                this.targetId = in.readByte();
                this.setBranchTaken(this.targetId, false);
                return true;
            case "Choice":
                this.readChoice(in);
                return true;
            case "Case":
                this.executeCase(script, in, game);
                return true;
            case "endChoice":
                this.endChoice(in);
                return true;
            case "EndScript":
                in.skipPayloadLength();
                this.ended = true;
                return true;
            default:
                return false;
        }
    }

    /**
     * Take the branch if its condition holds. Otherwise skip to the next
     * elseif, else or endif with the same branch ID.
     *
     * An elseif whose branch ID was already taken skips without testing.
     */
    private void executeIf(byte[] script, ScriptCursor in, boolean isElseIf) {
        in.skipPayloadLength();
        this.targetId = in.readByte();
        boolean negate = in.readByte() == 1;
        int conditionType = in.readByte();
        int conditionValue = in.readShort();
        if (isElseIf && this.isBranchTaken(this.targetId)) {
            in.position = this.skipToBranch(script, in.position, this.targetId);
            return;
        }

        boolean holds = ScriptConditions.evaluate(conditionType, conditionValue, this.gameState, this.saveData);
        if (negate) {
            holds = !holds;
        }

        if (holds) {
            this.setBranchTaken(this.targetId, true);
        } else {
            in.position = this.skipToBranch(script, in.position, this.targetId);
        }
    }

    /**
     * Store the Choice prompt and options. The command start is kept because
     * endChoice jumps back to it to repeat the menu.
     */
    private void readChoice(ScriptCursor in) {
        this.choiceStartOffset = in.position - ScriptCursor.OPCODE_BYTES;
        in.skipPayloadLength();
        this.choiceCount = in.readByte();
        int promptBytes = in.readShort();
        this.choicePrompt = in.readString(promptBytes);
        this.choiceOptions = new String[this.choiceCount];
        for (int option = 0; option < this.choiceCount; option++) {
            int optionBytes = in.readShort();
            this.choiceOptions[option] = in.readString(optionBytes);
        }

        this.unmarkedChoiceOption = in.readByte();
    }

    /**
     * Run the case body for the selected option or skip to the next case.
     *
     * After a case body has run, each later Case skips ahead to the next
     * Case or endChoice. Case numbers are one-based.
     */
    private void executeCase(byte[] script, ScriptCursor in, GameCanvas game) {
        in.skipPayloadLength();
        this.targetId = in.readByte();
        if (this.caseMatched) {
            in.position = this.skipToCase(script, in.position);
        } else if (game.gameState.choices.getSelectedIndex() + 1 != this.targetId) {
            in.position = this.skipToCase(script, in.position);
            this.caseMatched = false;
        } else {
            this.caseMatched = true;
        }
    }

    /**
     * Repeat the Choice after a case body or clear it when no case matched.
     *
     * Clearing nulls the prompt and the option texts. The option array
     * keeps its length.
     */
    private void endChoice(ScriptCursor in) {
        in.skipPayloadLength();
        if (this.caseMatched) {
            in.position = this.choiceStartOffset;
        } else {
            this.choicePrompt = null;
            for (int option = 0; option < this.choiceOptions.length; option++) {
                this.choiceOptions[option] = null;
            }

            this.unmarkedChoiceOption = 0;
        }

        this.caseMatched = false;
    }

    private void setBranchTaken(int branchId, boolean taken) {
        int bit = branchId % 8;
        if (taken) {
            this.takenBranchBits[branchId / 8] = (byte)(this.takenBranchBits[branchId / 8] | 1 << bit);
        } else {
            this.takenBranchBits[branchId / 8] = (byte)(this.takenBranchBits[branchId / 8] & ~(1 << bit));
        }
    }

    private boolean isBranchTaken(int branchId) {
        byte bits = this.takenBranchBits[branchId / 8];
        int bit = branchId % 8;
        return (bits & 1 << bit) != 0;
    }

    /**
     * Return the offset of the next elseif, else or endif with the branch ID.
     *
     * Other commands are skipped by their payload length. A nested if is
     * skipped that way too. A nested elseif, else or endif with another ID
     * is skipped by its fixed layout. The search throws at the script end
     * if no matching command exists. executeCommand then ignores the
     * failure.
     */
    private int skipToBranch(byte[] script, int offset, int branchId) {
        ScriptCursor in = new ScriptCursor(script, offset);
        while (true) {
            int commandStart = in.position;
            this.opcode = ScriptCursor.readOpcode(script, commandStart);
            in.position += ScriptCursor.OPCODE_BYTES;
            if (this.opcode.equals("elseif")) {
                in.skipPayloadLength();
                if (in.readByte() == branchId) {
                    return commandStart;
                }

                // Skip the negation flag, condition type and value.
                in.position += 4;
            } else if (this.opcode.equals("else") || this.opcode.equals("endif")) {
                in.skipPayloadLength();
                if (in.readByte() == branchId) {
                    return commandStart;
                }
            } else {
                int payloadBytes = in.readUnsignedShort();
                in.position += payloadBytes;
            }
        }
    }

    /** Return the offset of the next Case or endChoice command. */
    private int skipToCase(byte[] script, int offset) {
        ScriptCursor in = new ScriptCursor(script, offset);
        while (true) {
            int commandStart = in.position;
            this.opcode = ScriptCursor.readOpcode(script, commandStart);
            in.position += ScriptCursor.OPCODE_BYTES;
            if (this.opcode.equals("Case") || this.opcode.equals("endChoice")) {
                return commandStart;
            }

            int payloadBytes = in.readUnsignedShort();
            in.position += payloadBytes;
        }
    }
}
