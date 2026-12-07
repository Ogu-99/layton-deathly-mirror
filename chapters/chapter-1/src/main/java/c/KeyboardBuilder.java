package c;

/** Creates keyboard images and attaches them in the original draw order. */
final class KeyboardBuilder {
    /**
     * Build a keyboard and attach its nodes. The canvas is not used.
     *
     * See {@link KeyboardInput#create} for the layout and length rules.
     */
    static KeyboardInput build(GameCanvas canvas, int layout, boolean allowLayoutSwitching, int maxLength) {
        KeyboardInput keyboard = new KeyboardInput();
        keyboard.inputEnabled = true;
        keyboard.dialogState = 1;
        keyboard.characterRow = 0;
        keyboard.focusArea = 0;
        keyboard.selectedColumns[keyboard.focusArea] = 0;
        keyboard.text = "";
        keyboard.submittedText = "";
        keyboard.buttonPressDraws = 0;
        keyboard.buttonPressed = false;
        keyboard.allowLayoutSwitching = true;
        keyboard.rejectReservedNames = false;
        loadImages(keyboard);
        placeControls(keyboard, layout, allowLayoutSwitching);
        placeCharacterSlots(keyboard, layout, maxLength);
        KeyboardState.createCaret(keyboard);
        ((TextLabel)keyboard.caret).setAlignment(1);

        return keyboard;
    }

    private static void loadImages(KeyboardInput keyboard) {
        String[] assetNames = new String[]{
            "bg_hanyou.jpg",
            "key0.gif",
            "key1.gif",
            "key2.gif",
            "nazo_key0.gif",
            "nazo_key1.gif",
            "nazo_key2.gif",
            "nazo_key3.gif",
            "key_waku0.gif",
            "nazo_textbox.gif",
            "p_key0.gif",
            "p_key1.gif",
            "p_key2.gif",
            "p_key3.gif",
            "p_key4.gif",
            "p_key5.gif"
        };
        keyboard.resources.load(assetNames);

        // Inferred from use. Slot 0 is the background and slots 1..7 hold
        // the key faces for layouts 0..6.
        // Slot 8 is a frame and slot 9 is the answer slot template. Slots
        // 10..12 are the layout buttons, 13 submit, 14 delete and 15 space.
        // Slot 16 is the message panel from the common resources.
        for (int image = 0; image < 17; image++) {
            if (image == 16) {
                keyboard.images[image] = ImageSprite.create(GameCanvas.commonResources.image("win_small2.gif"));
            } else {
                keyboard.images[image] = ImageSprite.create(keyboard.resources.image(assetNames[image]));
            }
        }

        keyboard.highlights[0] = createHighlight(0);
        keyboard.highlights[1] = createHighlight(1);
        keyboard.highlights[2] = createHighlight(1);
        keyboard.highlights[3] = createHighlight(1);
        keyboard.highlights[4] = createHighlight(2);
        keyboard.highlights[5] = createHighlight(2);
        keyboard.highlights[6] = createHighlight(3);
        keyboard.highlights[7] = createHighlight(4);
    }

    private static RectangleNode createHighlight(int sizeIndex) {
        int[] size = KeyboardState.HIGHLIGHT_SIZES[sizeIndex];
        return RectangleNode.create(size[0], size[1], 0, 255, 0, 0, 128);
    }

    private static void attachImage(KeyboardInput keyboard, int imageIndex, int positionIndex) {
        int[] position = KeyboardState.IMAGE_POSITIONS[positionIndex];
        keyboard.addChildAt(keyboard.images[imageIndex], position[0], position[1]);
    }

    private static void placeControls(KeyboardInput keyboard, int layout, boolean allowLayoutSwitching) {
        keyboard.addChild(keyboard.images[0]);
        attachImage(keyboard, 1, 0);
        attachImage(keyboard, 2, 0);
        attachImage(keyboard, 3, 0);
        attachImage(keyboard, 4, 1);
        attachImage(keyboard, 5, 1);
        attachImage(keyboard, 6, 2);
        attachImage(keyboard, 7, 3);
        keyboard.addChildAt(keyboard.highlights[1], 8, 150);
        keyboard.addChildAt(keyboard.highlights[2], 57, 150);
        keyboard.addChildAt(keyboard.highlights[3], 106, 150);
        keyboard.addChildAt(keyboard.highlights[4], 164, 150);
        keyboard.addChildAt(keyboard.highlights[5], 238, 150);
        keyboard.addChildAt(keyboard.highlights[6], 118, 190);
        attachImage(keyboard, 8, 4);
        attachImage(keyboard, 10, 5);
        attachImage(keyboard, 11, 6);
        attachImage(keyboard, 12, 7);
        attachImage(keyboard, 14, 9);
        keyboard.addChildAt(keyboard.highlights[0], keyboard.gridX[0], keyboard.gridY[0]);
        if (layout >= 3) {
            keyboard.images[14].setPosition(KeyboardState.IMAGE_POSITIONS[11][0], KeyboardState.IMAGE_POSITIONS[11][1]);
        }

        attachImage(keyboard, 13, 10);
        attachImage(keyboard, 15, 8);
        int[] promptPosition = KeyboardState.MESSAGE_POSITIONS[0];
        keyboard.addChildAt(keyboard.images[16], promptPosition[0], promptPosition[1]);
        keyboard.messageText = MarkupText.create("");
        int[] messagePosition = KeyboardState.MESSAGE_TEXT_POSITIONS[0];
        keyboard.images[16].addChildAt(keyboard.messageText, messagePosition[0], messagePosition[1]);
        keyboard.images[16].setVisible(false);
        keyboard.setKeyboardLayout(layout);
        keyboard.allowLayoutSwitching = allowLayoutSwitching;
        if (layout >= 3) {
            keyboard.highlights[5].setPosition(237, 190);
        }

        keyboard.addChildAt(keyboard.highlights[7], 44, 70);
    }

    private static void placeCharacterSlots(KeyboardInput keyboard, int layout, int maxLength) {
        int[][] slotPositions = KeyboardState.ANSWER_SLOT_X;
        int textOffsetX = KeyboardState.answerTextOffsetX;
        int textY = KeyboardState.answerTextY;
        int slotY = KeyboardState.answerSlotY;

        for (int slot = 0; slot < keyboard.maxLength; slot++) {
            KeyboardState.createCharacterLabel(keyboard, slot);
            ((TextLabel)keyboard.characterLabels[slot]).setAlignment(1);
        }

        if (!keyboard.allowLayoutSwitching) {
            keyboard.images[10].setVisible(false);
            keyboard.images[11].setVisible(false);
            keyboard.images[12].setVisible(false);
            keyboard.images[15].setVisible(false);
        }

        // Answer layouts draw one background per slot. Slots past the answer
        // length stay hidden.
        if (layout >= 3) {
            for (int slot = 0; slot < 4; slot++) {
                keyboard.images[8].setVisible(false);
                if (slot < maxLength) {
                    keyboard.slotBackgrounds[slot] = ImageSprite.copyImagePlacement((ImageSprite)keyboard.images[9]);
                    keyboard.addChildAt(keyboard.slotBackgrounds[slot], slotPositions[maxLength - 1][slot], slotY);
                    int labelX = 7 + slotPositions[maxLength - 1][slot] + textOffsetX;
                    keyboard.addChildAt(keyboard.characterLabels[slot], labelX, textY);
                    keyboard.slotBackgrounds[slot].setVisible(true);
                } else if (slot < 4) {
                    keyboard.slotBackgrounds[slot] = ImageSprite.copyImagePlacement((ImageSprite)keyboard.images[9]);
                    keyboard.addChildAt(keyboard.slotBackgrounds[slot], slotPositions[3][slot], slotY);
                    keyboard.slotBackgrounds[slot].setVisible(false);
                }
            }

            keyboard.maxLength = maxLength;
        } else if (maxLength > 0 && maxLength < keyboard.maxLength) {
            keyboard.maxLength = maxLength;
        }

    }
}
