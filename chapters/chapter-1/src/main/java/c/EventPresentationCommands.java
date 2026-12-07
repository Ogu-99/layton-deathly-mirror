package c;

/**
 * Decoding of the commands that EventScene presents.
 *
 * These commands have no effect inside the interpreter. Their operands go
 * into the public fields of EventScript. EventCommands then starts the
 * presentation. Unknown opcodes read nothing beyond their name. The next
 * opcode name is then read from the unknown command's length field.
 */
final class EventPresentationCommands {
    private EventPresentationCommands() {
    }

    /** Store the operands of a presentation command. */
    static void decode(EventScript script, ScriptCursor in) {
        switch (script.opcode) {
            case "FadeIn":
            case "FadeOut":
            case "Vibe":
            case "ShakeBG":
            case "ShakeALL":
            case "Wait":
                in.skipPayloadLength();
                script.frameCount = in.readUnsignedByte();
                break;
            case "Shake":
            case "ShakeSP":
                in.skipPayloadLength();
                script.frameCount = in.readUnsignedByte();
                script.targetId = in.readUnsignedByte();
                break;
            case "SpFadeIn":
            case "SpFadeOut":
                in.skipPayloadLength();
                script.targetId = in.readUnsignedByte();
                script.frameCount = in.readUnsignedByte();
                break;
            case "ObjFadeIn":
            case "ObjFadeOut":
                in.skipPayloadLength();
                script.targetId = in.readUnsignedByte();
                script.objectIndex = in.readUnsignedByte();
                script.frameCount = in.readUnsignedByte();
                break;
            case "PluralIn":
            case "PluralOut":
                readPlural(script, in);
                break;
            case "AddObject":
                readAddObject(script, in);
                break;
            case "AddSprite":
                in.skipPayloadLength();
                script.targetId = in.readUnsignedByte();
                script.x = in.readShort();
                script.y = in.readShort();
                script.animationIndex = in.readUnsignedByte();
                break;
            case "ChangeAni":
            case "ChangeLAni":
                in.skipPayloadLength();
                script.targetId = in.readUnsignedByte();
                script.animationIndex = in.readUnsignedByte();
                break;
            case "reverseSP":
            case "SetBG":
                in.skipPayloadLength();
                script.targetId = in.readUnsignedByte();
                break;
            case "KeyWait":
            case "reverseBG":
            case "inTitle":
            case "LukeLetter":
            case "AdhereMsg":
                in.skipPayloadLength();
                break;
            default:
                decodeWindowOrResource(script, in);
        }
    }

    private static void decodeWindowOrResource(EventScript script, ScriptCursor in) {
        switch (script.opcode) {
            case "InfoWindow":
                in.skipPayloadLength();
                script.infoWindowKind = in.readUnsignedByte();
                script.targetId = in.readUnsignedByte();
                break;
            case "TextWindow":
                readTextWindow(script, in);
                break;
            case "BGMask":
                in.skipPayloadLength();
                script.maskRed = in.readUnsignedByte();
                script.maskGreen = in.readUnsignedByte();
                script.maskBlue = in.readUnsignedByte();
                script.maskAlpha = in.readUnsignedByte();
                break;
            case "PlaySound":
            case "PlayRSound":
                readSound(script, in);
                break;
            case "StopSound":
                in.skipPayloadLength();
                script.audioChannel = in.readUnsignedByte();
                break;
            case "PlayMovie":
                // The first payload byte is the name length. The upstream
                // LaytonDocomoTool parser reads an ID byte before it.
                // No chapter 1 script uses PlayMovie. The decoded scripts
                // therefore cannot confirm either layout.
                in.skipPayloadLength();
                script.movieFileName = in.readString(in.readUnsignedByte());
                break;
            case "LoadData":
                in.skipPayloadLength();
                script.dataResourceNames = new String[in.readUnsignedByte()];
                readNames(in, script.dataResourceNames);
                break;
            case "LoadBG":
                in.skipPayloadLength();
                script.backgroundResourceNames = new String[in.readUnsignedByte()];
                readNames(in, script.backgroundResourceNames);
                break;
            case "LoadSP":
                readSpriteBundleNames(script, in);
                break;
            default:
                break;
        }
    }

    /**
     * Read a TextWindow payload.
     *
     * The layout is a balloon tail byte, a speaker ID byte, a 16-bit text
     * length and the markup text. The speaker ID also identifies the
     * character sprite that animates while the text shows.
     */
    private static void readTextWindow(EventScript script, ScriptCursor in) {
        in.skipPayloadLength();
        script.speakerSide = in.readByte();
        script.targetId = in.readByte();
        int textBytes = in.readShort();
        script.dialogueText = in.readString(textBytes);
    }

    private static void readPlural(EventScript script, ScriptCursor in) {
        in.skipPayloadLength();
        int count = in.readUnsignedByte();
        script.pluralTargetIds = new int[count];
        for (int i = 0; i < count; i++) {
            script.pluralTargetIds[i] = in.readUnsignedByte();
        }

        script.frameCount = in.readUnsignedByte();
    }

    private static void readAddObject(EventScript script, ScriptCursor in) {
        in.skipPayloadLength();
        script.targetId = in.readUnsignedByte();
        script.objectIndex = in.readUnsignedByte();
        script.animationIndex = in.readUnsignedByte();
        script.x = in.readShort();
        script.y = in.readShort();
        script.playbackMode = in.readUnsignedByte();
    }

    /**
     * Read a PlaySound or PlayRSound payload.
     *
     * The layout is a channel byte, a one-byte name length, the name and a
     * flag byte. The value 1 in the flag asks for a restart after the
     * application resumes.
     */
    private static void readSound(EventScript script, ScriptCursor in) {
        in.skipPayloadLength();
        script.audioChannel = in.readUnsignedByte();
        int nameBytes = in.readUnsignedByte();
        script.soundResourceName = in.readString(nameBytes);
        script.restartSoundOnResume = in.readUnsignedByte() == 1;
    }

    /**
     * Fill a name array that is already stored in an EventScript field.
     *
     * Each name has a one-byte length. A failed read leaves the remaining
     * entries null.
     */
    private static void readNames(ScriptCursor in, String[] names) {
        for (int i = 0; i < names.length; i++) {
            int nameBytes = in.readUnsignedByte();
            names[i] = in.readString(nameBytes);
        }
    }

    /**
     * Read the LoadSP bundle codes.
     *
     * Codes 0, 1 and 2 select a bundle. Other codes leave the entry null.
     * The last code read also stays in {@link EventScript#targetId}.
     */
    private static void readSpriteBundleNames(EventScript script, ScriptCursor in) {
        in.skipPayloadLength();
        int count = in.readUnsignedByte();
        script.spriteBundleNames = new String[count];
        for (int i = 0; i < count; i++) {
            script.targetId = in.readUnsignedByte();
            if (script.targetId == 0) {
                script.spriteBundleNames[i] = "layton.dat";
            } else if (script.targetId == 1) {
                script.spriteBundleNames[i] = "luke.dat";
            } else if (script.targetId == 2) {
                script.spriteBundleNames[i] = "bridge.dat";
            }
        }
    }
}
