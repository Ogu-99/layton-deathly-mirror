package c;

/**
 * On-screen keyboard for the player name and typed puzzle answers.
 *
 * Input changes state. Drawing advances the caret and button animations.
 * The scene polls {@link #getSubmittedText()} for a nonempty answer.
 */
public final class KeyboardInput extends KeyboardState {
    int activeHighlight;
    // Pressed button images return to rest on the fourth draw after input.
    int buttonPressDraws = 0;
    boolean buttonPressed = false;

    /**
     * Create a keyboard with an optional prompt shown before editing.
     *
     * Layouts 0..2 are hiragana, katakana and a Latin, digit and symbol
     * page for name entry. Layouts 3..6 are hiragana, katakana, uppercase
     * Latin and numeric answers. Answer layouts require a length of 1..4
     * and no layout switching. Name entry allows eight characters unless
     * {@code maxLength} is 1..7. Reserved-name rejection refuses Layton
     * and Luke written in katakana.
     *
     * The prompt is message markup. The method appends an {@code [end]}
     * tag. A null or empty prompt starts editing at once.
     */
    public static KeyboardInput create(
        GameCanvas canvas,
        int layout,
        boolean allowLayoutSwitching,
        int maxLength,
        boolean rejectReservedNames,
        String prompt
    ) {
        KeyboardInput keyboard = build(canvas, layout, allowLayoutSwitching, maxLength);
        keyboard.rejectReservedNames = rejectReservedNames;
        if (prompt != null && !prompt.equals("")) {
            keyboard.images[16].setVisible(true);
            ((MarkupText)keyboard.messageText).setText(prompt.concat("[end]"));
            keyboard.dialogState = 0;
        }

        return keyboard;
    }

    private static KeyboardInput build(GameCanvas canvas, int layout, boolean allowLayoutSwitching, int maxLength) {
        return KeyboardBuilder.build(canvas, layout, allowLayoutSwitching, maxLength);
    }

    /**
     * Clear the answer and return to the editing state.
     *
     * Reset the character row to 0. Keep the focus area, the selected
     * column and the layout. The message panel stays as it is. Input that
     * a submission disabled stays disabled.
     */
    public final void clearText() {
        super.dialogState = 1;
        super.characterRow = 0;
        if (super.characterLabels != null) {
            for (int slot = 0; slot < super.characterLabels.length; slot++) {
                ((TextLabel)super.characterLabels[slot]).setText("");
            }
        }

        super.text = "";
        super.submittedText = "";
        this.buttonPressDraws = 0;
        this.buttonPressed = false;
    }

    void resetButtonPositions() {
        super.images[10].setPosition(KeyboardState.IMAGE_POSITIONS[5][0], KeyboardState.IMAGE_POSITIONS[5][1]);
        super.images[11].setPosition(KeyboardState.IMAGE_POSITIONS[6][0], KeyboardState.IMAGE_POSITIONS[6][1]);
        super.images[12].setPosition(KeyboardState.IMAGE_POSITIONS[7][0], KeyboardState.IMAGE_POSITIONS[7][1]);
        super.images[13].setPosition(KeyboardState.IMAGE_POSITIONS[10][0], KeyboardState.IMAGE_POSITIONS[10][1]);
        super.images[14].setPosition(KeyboardState.IMAGE_POSITIONS[9][0], KeyboardState.IMAGE_POSITIONS[9][1]);
        if (super.keyboardLayout >= 3) {
            super.images[14].setPosition(KeyboardState.IMAGE_POSITIONS[11][0], KeyboardState.IMAGE_POSITIONS[11][1]);
        }

        super.images[15].setPosition(KeyboardState.IMAGE_POSITIONS[8][0], KeyboardState.IMAGE_POSITIONS[8][1]);
    }

    /**
     * Show a layout's key faces and make it current unless switching is
     * disabled. The builder sets the first layout before applying the flag.
     */
    void setKeyboardLayout(int layout) {
        if (super.allowLayoutSwitching) {
            for (int index = 0; index < 7; index++) {
                super.images[1 + index].setVisible(false);
            }

            super.images[1 + layout].setVisible(true);
            super.keyboardLayout = layout;
        }
    }

    /** Show one highlight and align the button highlights to their images. */
    void selectHighlight(int index) {
        for (int highlight = 0; highlight < 8; highlight++) {
            super.highlights[highlight].setVisible(false);
        }

        this.activeHighlight = index;
        super.highlights[index].setVisible(true);
        super.highlights[1].setPosition(super.images[10].x - 1, super.images[10].y - 1);
        super.highlights[2].setPosition(super.images[11].x - 1, super.images[11].y - 1);
        super.highlights[3].setPosition(super.images[12].x - 1, super.images[12].y - 1);
        super.highlights[4].setPosition(super.images[15].x - 1, super.images[15].y - 1);
        super.highlights[5].setPosition(super.images[14].x - 1, super.images[14].y - 1);
        super.highlights[6].setPosition(super.images[13].x - 1, super.images[13].y - 1);
    }

    String[] characterRowValues() {
        return characterTables[keyboardLayout][characterRow];
    }

    String selectedCharacter() {
        return characterRowValues()[selectedColumns[focusArea]];
    }

    /**
     * Match columns for a move to the action row (1) or to the grid (other).
     * Without layout switching only delete remains in the action row. A move
     * there from a grid column below 13 focuses the submit button instead.
     */
    void syncColumns(int toActions) {
        if (toActions == 1) {
            if (super.allowLayoutSwitching) {
                if (super.selectedColumns[0] < 3) {
                    super.selectedColumns[1] = 0;
                    return;
                }

                if (super.selectedColumns[0] < 6) {
                    super.selectedColumns[1] = 1;
                    return;
                }

                if (super.selectedColumns[0] < 9) {
                    super.selectedColumns[1] = 2;
                    return;
                }

                if (super.selectedColumns[0] < 13) {
                    super.selectedColumns[1] = 3;
                    return;
                }

                super.selectedColumns[1] = 4;
                return;
            }

            super.selectedColumns[1] = 4;
            if (super.selectedColumns[0] < 13) {
                super.focusArea = 2;
                return;
            }
        } else {
            if (super.selectedColumns[1] == 0) {
                super.selectedColumns[0] = 1;
                return;
            }

            if (super.selectedColumns[1] == 1) {
                super.selectedColumns[0] = 4;
                return;
            }

            if (super.selectedColumns[1] == 2) {
                super.selectedColumns[0] = 7;
                return;
            }

            if (super.selectedColumns[1] == 3) {
                super.selectedColumns[0] = 10;
                return;
            }

            if (super.selectedColumns[1] == 4) {
                super.selectedColumns[0] = 14;
            }
        }
    }

    /**
     * Apply an input action: 0 up, 1 down, 2 left, 3 right, 4 confirm,
     * 5 submit or 6 delete. Only confirm dismisses a prompt or the rejected
     * name message. The call does nothing while input is disabled.
     */
    public final void handleInput(int action) {
        if (!inputEnabled) {
            return;
        }

        buttonPressed = true;
        switch (dialogState) {
            case 0:
                if (action == 4) {
                    images[16].setVisible(false);
                    dialogState = 1;
                }
                break;
            case 1:
                switch (action) {
                    case 0 -> KeyboardNavigation.up(this);
                    case 1 -> KeyboardNavigation.down(this);
                    case 2 -> KeyboardNavigation.left(this);
                    case 3 -> KeyboardNavigation.right(this);
                    case 4 -> KeyboardEditing.confirm(this);
                    case 5 -> KeyboardEditing.submit(this, true);
                    case 6 -> KeyboardEditing.backspace(this);
                }
                break;
            case 2:
                if (action == 4) {
                    images[16].setVisible(false);
                    clearText();
                }
        }
    }

    /** Return the submitted answer or an empty string while waiting for one. */
    public final String getSubmittedText() {
        return super.submittedText;
    }

    /** Append a character or replace the last when the answer is full. */
    void appendCharacter(String character) {
        if (super.text.length() < super.maxLength) {
            super.text = super.text + character;
        } else {
            super.text = super.text.substring(0, super.text.length() - 1) + character;
        }

        int lastCharacter = super.text.length() - 1;
        ((TextLabel)super.characterLabels[lastCharacter]).setText(super.text.substring(lastCharacter));
    }

    void appendSpace() {
        this.appendCharacter("　");
    }

    void deleteCharacter() {
        if (super.text.length() != 0) {
            if (super.text.length() == 1) {
                super.text = "";
            } else {
                super.text = super.text.substring(0, super.text.length() - 1);
            }

            for (int slot = 0; slot < super.maxLength; slot++) {
                if (slot < super.text.length()) {
                    ((TextLabel)super.characterLabels[slot]).setText(super.text.substring(slot, slot + 1));
                } else {
                    ((TextLabel)super.characterLabels[slot]).setText("");
                }
            }
        }
    }

    @Override
    protected final void updateControls() {
        this.updateCaret();
        if (this.buttonPressed) {
            this.buttonPressDraws++;
            if (this.buttonPressDraws > 3) {
                this.resetButtonPositions();
                this.buttonPressed = !this.buttonPressed;
                this.buttonPressDraws = 0;
            }
        }

        // Any fade state other than 0 re-enables input. The reason is not
        // established.
        if (super.fadeState != 0) {
            super.inputEnabled = true;
        }

        switch (super.focusArea) {
            case 0:
                if (super.keyboardLayout >= 5) {
                    this.selectHighlight(7);
                } else {
                    this.selectHighlight(0);
                }

                int highlightX = gridX[keyboardLayout] + selectedColumns[focusArea] * cellWidth[keyboardLayout];
                int highlightY = gridY[keyboardLayout] + characterRow * cellHeight[keyboardLayout];
                highlights[activeHighlight].setPosition(highlightX, highlightY);
                return;
            case 1:
                if (super.keyboardLayout >= 3) {
                    super.selectedColumns[super.focusArea] = 4;
                }

                this.selectHighlight(super.selectedColumns[super.focusArea] + 1);
                return;
            case 2:
                this.selectHighlight(6);
        }
    }

    /**
     * Set whether input is accepted and focus the first grid column.
     *
     * Both values move focus to the character grid and reset the button
     * positions. The character row is kept. After focus left the grid
     * downward that row is one past the last grid row. Call
     * {@link #clearText} before more input to reset the row.
     */
    public final void setInputEnabled(boolean enabled) {
        super.inputEnabled = enabled;
        super.focusArea = 0;
        super.selectedColumns[super.focusArea] = 0;
        this.resetButtonPositions();
    }

    // A fade-out hides the keyboard at once. A fade-in shows it at the end.
    @Override
    protected final void updateVisibility() {
        if (super.fadeState != 0) {
            if (super.fadeState == 1) {
                super.visible = false;
                super.fadeState = 2;
                return;
            }

            if (super.fadeState == 2) {
                super.fadeState = 0;
                return;
            }

            if (super.fadeState == 3) {
                if (++super.fadeFrame == super.fadeFrames) {
                    super.fadeState = 4;
                    return;
                }
            } else if (super.fadeState == 4) {
                super.visible = true;
                super.fadeState = 0;
            }
        }
    }

    /** Detach keyboard controls and release the privately loaded images. */
    public final void release() {
        for (int image = 16; image >= 0; image--) {
            if (super.images[image] != null) {
                super.images[image].detach();
                super.images[image] = null;
            }
        }

        for (int highlight = 7; highlight >= 0; highlight--) {
            if (super.highlights[highlight] != null) {
                super.highlights[highlight].detach();
                super.highlights[highlight] = null;
            }
        }

        for (int slot = super.maxLength - 1; slot >= 0; slot--) {
            if (super.characterLabels[slot] != null) {
                super.characterLabels[slot].detach();
                super.characterLabels[slot] = null;
            }
        }

        for (int background = 3; background >= 0; background--) {
            super.slotBackgrounds[background] = null;
        }

        if (super.messageText != null) {
            super.messageText.detach();
            super.messageText = null;
        }

        if (super.caret != null) {
            super.caret.detach();
            super.caret = null;
        }

        super.text = "";
        super.submittedText = "";
        this.buttonPressDraws = 0;
        this.buttonPressed = false;

        try {
            super.resources.release();
        } catch (Exception failure) {
            // The phone game ignores resource cleanup failures on scene exit.
        }

        System.gc();
    }
}
