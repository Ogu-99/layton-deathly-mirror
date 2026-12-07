package c;

/** Character entry, action-button presses and submission checks. */
final class KeyboardEditing {
    /** Act on the confirm key for the focused grid, action row or submit. */
    static void confirm(KeyboardInput keyboard) {
        switch (keyboard.focusArea) {
            case 0 -> enterSelectedCharacter(keyboard);
            case 1 -> pressAction(keyboard);
            case 2 -> submit(keyboard, false);
        }
    }

    private static void enterSelectedCharacter(KeyboardInput keyboard) {
        AudioPlayer.play(1, GameCanvas.commonResources.sound("se_011.mld"), 100, 0);
        String character = null;
        if (keyboard.selectedCharacter().equals("ENCODE_1")) {
            byte[] dashBytes = new byte[]{-127, 96};

            try {
                character = new String(dashBytes, "SJIS_i");
                keyboard.appendCharacter(character);
            } catch (Exception encodingFailure) {
                // The bytes 0x81 0x60 are a wave dash. The key needs the
                // phone-specific SJIS_i charset and adds nothing without it.
            }

            return;
        } else if (keyboard.selectedCharacter().equals("ENCODE_2")) {
            byte[] minusBytes = new byte[]{-127, 124};

            try {
                character = new String(minusBytes, "SJIS_i");
                keyboard.appendCharacter(character);
            } catch (Exception encodingFailure) {
                // The bytes 0x81 0x7C are a minus sign. The key needs the
                // phone-specific SJIS_i charset and adds nothing without it.
            }

            return;
        } else {
            keyboard.appendCharacter(keyboard.selectedCharacter());
            return;
        }
    }

    private static void pressImage(KeyboardInput keyboard, int image, int positionIndex) {
        int[] position = KeyboardState.IMAGE_POSITIONS[positionIndex];
        keyboard.images[image].setPosition(position[0] + 1, position[1] + 1);
    }

    // Action columns 0..2 pick a layout. Column 3 adds a space and column 4
    // deletes the last character.
    private static void pressAction(KeyboardInput keyboard) {
        if (keyboard.selectedColumns[keyboard.focusArea] < 3) {
            AudioPlayer.play(1, GameCanvas.commonResources.sound("se_011.mld"), 100, 0);
            keyboard.setKeyboardLayout(keyboard.selectedColumns[keyboard.focusArea]);
            keyboard.images[10 + keyboard.selectedColumns[keyboard.focusArea]]
                .setPosition(
                    KeyboardState.IMAGE_POSITIONS[5 + keyboard.selectedColumns[keyboard.focusArea]][0] + 1,
                    KeyboardState.IMAGE_POSITIONS[5 + keyboard.selectedColumns[keyboard.focusArea]][1] + 1
                );
            return;
        } else {
            if (keyboard.selectedColumns[keyboard.focusArea] == 3) {
                AudioPlayer.play(1, GameCanvas.commonResources.sound("se_011.mld"), 100, 0);
                pressImage(keyboard, 15, 8);
                keyboard.appendSpace();
            } else if (keyboard.selectedColumns[keyboard.focusArea] == 4) {
                AudioPlayer.play(1, GameCanvas.commonResources.sound("se_004.mld"), 100, 0);
                keyboard.deleteCharacter();
                pressImage(keyboard, 14, 9);
                if (keyboard.keyboardLayout >= 3) {
                    pressImage(keyboard, 14, 11);
                }

                return;
            }

            return;
        }
    }

    /**
     * Accept the answer unless it is a rejected reserved name.
     *
     * An accepted answer is copied to the submitted text. A nonempty one also
     * disables input. A rejected name opens the message panel. Set
     * {@code shortcut} when the submit key was pressed outside the submit
     * button. That moves focus to the button and selects the kanji wording
     * of the rejection message.
     */
    static void submit(KeyboardInput keyboard, boolean shortcut) {
        if (shortcut) {
            keyboard.focusArea = 2;
        }

        boolean allowed = true;
        for (String reservedName : KeyboardState.RESERVED_NAMES) {
            if (reservedName.equals(keyboard.text) && keyboard.rejectReservedNames) {
                allowed = false;
                break;
            }
        }
        if (allowed) {
            if (!keyboard.text.equals("")) {
                String sound = keyboard.keyboardLayout < 3 ? "se_002.mld" : "se_011.mld";
                AudioPlayer.play(1, GameCanvas.commonResources.sound(sound), 100, 0);
                keyboard.inputEnabled = false;
            }
            keyboard.submittedText = keyboard.text;
            int[] position = KeyboardState.IMAGE_POSITIONS[10];
            keyboard.images[13].setPosition(position[0] + 1, position[1] + 1);
            return;
        }

        AudioPlayer.play(1, GameCanvas.commonResources.sound("se_002.mld"), 100, 0);
        keyboard.images[16].setVisible(true);
        keyboard.messageText.setPosition(shortcut ? 32 : 22, KeyboardState.MESSAGE_TEXT_POSITIONS[1][1]);

        // Rough English: That name cannot be used... The two wordings differ
        // only in kanji versus kana for "can use".
        String message = shortcut ? "その名前は使えません…。[end]" : "その名前はつかえません…。[end]";
        ((MarkupText)keyboard.messageText).setText(message);
        keyboard.dialogState = 2;
    }

    static void backspace(KeyboardInput keyboard) {
        AudioPlayer.play(1, GameCanvas.commonResources.sound("se_004.mld"), 100, 0);
        keyboard.deleteCharacter();
        pressImage(keyboard, 14, 9);
        if (keyboard.keyboardLayout >= 3) {
            pressImage(keyboard, 14, 11);
        }
    }
}
