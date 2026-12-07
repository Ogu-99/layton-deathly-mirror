package c;

/**
 * Directional transitions between the character grid and action buttons.
 *
 * Focus area 0 is the grid, 1 the action row and 2 the submit button. The
 * answer layouts mark omitted grid cells with a fullwidth bar. Left and right
 * skip those cells. Moving down onto one jumps to the action row.
 */
final class KeyboardNavigation {
    static void up(KeyboardInput keyboard) {
        AudioPlayer.play(1, GameCanvas.commonResources.sound("se_018.mld"), 100, 0);
        switch (keyboard.focusArea) {
            case 0:
                if (--keyboard.characterRow < 0) {
                    keyboard.focusArea = 2;
                    keyboard.syncColumns(1);
                }

                return;
            case 1:
                keyboard.characterRow = keyboard.characterTables[keyboard.keyboardLayout].length - 1;
                keyboard.focusArea = 0;
                if (keyboard.selectedColumns[keyboard.focusArea] >= keyboard.characterRowValues().length - 1) {
                    keyboard.selectedColumns[keyboard.focusArea] = keyboard.characterRowValues().length - 1;
                }

                return;
            case 2:
                if (keyboard.allowLayoutSwitching) {
                    keyboard.focusArea = 1;
                } else {
                    keyboard.characterRow = keyboard.characterTables[keyboard.keyboardLayout].length - 1;
                    keyboard.focusArea = 0;
                    if (keyboard.selectedColumns[keyboard.focusArea] >= keyboard.characterRowValues().length - 1) {
                        keyboard.selectedColumns[keyboard.focusArea] = keyboard.characterRowValues().length - 1;
                    }

                    if (keyboard.selectedCharacter().equals("｜")) {
                        keyboard.characterRow--;
                        if (keyboard.selectedCharacter().equals("｜")) {
                            keyboard.characterRow--;
                        }

                        return;
                    }
                }

                return;
            default:
                return;
        }
    }

    static void down(KeyboardInput keyboard) {
        AudioPlayer.play(1, GameCanvas.commonResources.sound("se_018.mld"), 100, 0);
        switch (keyboard.focusArea) {
            case 0:
                if (++keyboard.characterRow >= keyboard.characterTables[keyboard.keyboardLayout].length) {
                    keyboard.focusArea = 1;
                    keyboard.syncColumns(1);
                    return;
                } else {
                    if (keyboard.selectedColumns[keyboard.focusArea] >= keyboard.characterRowValues().length - 1) {
                        keyboard.selectedColumns[keyboard.focusArea] = keyboard.characterRowValues().length - 1;
                    } else if (keyboard.selectedCharacter().equals("｜")) {
                        keyboard.selectedColumns[keyboard.focusArea]++;
                        keyboard.focusArea = 1;
                        keyboard.syncColumns(1);
                        return;
                    }

                    return;
                }
            case 1:
                keyboard.focusArea = 2;
                return;
            case 2:
                keyboard.characterRow = 0;
                keyboard.focusArea = 0;
                if (keyboard.selectedColumns[keyboard.focusArea] >= keyboard.characterRowValues().length - 1) {
                    keyboard.selectedColumns[keyboard.focusArea] = keyboard.characterRowValues().length - 1;
                }

                return;
            default:
                return;
        }
    }

    static void left(KeyboardInput keyboard) {
        if (keyboard.focusArea != 2) {
            AudioPlayer.play(1, GameCanvas.commonResources.sound("se_018.mld"), 100, 0);
        }

        switch (keyboard.focusArea) {
            case 0:
                if (--keyboard.selectedColumns[keyboard.focusArea] < 0) {
                    keyboard.selectedColumns[keyboard.focusArea] = keyboard.characterRowValues().length - 1;
                }

                if (keyboard.selectedCharacter().equals("｜")) {
                    keyboard.selectedColumns[keyboard.focusArea]--;
                }

                return;
            case 1:
                if (keyboard.allowLayoutSwitching) {
                    if (--keyboard.selectedColumns[keyboard.focusArea] < 0) {
                        keyboard.selectedColumns[keyboard.focusArea] = 4;
                    }

                    keyboard.syncColumns(0);
                } else {
                    keyboard.focusArea = 2;
                }

                return;
            default:
                return;
        }
    }

    static void right(KeyboardInput keyboard) {
        // Name layouts skip the cursor sound on the submit button. Answer
        // layouts skip it on the action row instead.
        if (keyboard.focusArea != 2 && keyboard.keyboardLayout < 3) {
            AudioPlayer.play(1, GameCanvas.commonResources.sound("se_018.mld"), 100, 0);
        } else if (keyboard.focusArea != 1 && keyboard.keyboardLayout >= 3) {
            AudioPlayer.play(1, GameCanvas.commonResources.sound("se_018.mld"), 100, 0);
        }

        if (keyboard.focusArea == 0) {
            if (++keyboard.selectedColumns[keyboard.focusArea] >= keyboard.characterRowValues().length) {
                keyboard.selectedColumns[keyboard.focusArea] = 0;
            }

            if (keyboard.selectedCharacter().equals("｜")) {
                keyboard.selectedColumns[keyboard.focusArea]++;
            }
        } else if (keyboard.allowLayoutSwitching) {
            if (keyboard.focusArea == 1) {
                if (++keyboard.selectedColumns[keyboard.focusArea] >= 5) {
                    keyboard.selectedColumns[keyboard.focusArea] = 0;
                }

                keyboard.syncColumns(0);
            }
        } else if (keyboard.focusArea == 2) {
            keyboard.focusArea = 1;
            keyboard.syncColumns(0);
        }
    }

}
