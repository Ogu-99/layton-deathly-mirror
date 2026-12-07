package scene;

import c.BitmapNumber;
import c.ImageSprite;
import c.MarkupText;
import com.nttdocomo.ui.Graphics;
import com.nttdocomo.ui.PalettedImage;
import nazo.PuzzleItemGroup;

/**
 * The panels and buttons of one hint screen.
 *
 * Each panel exists in three palettes, one for each hint tab. A panel
 * carries its tab image, so moving between tab buttons switches panels.
 * PuzzleScene.hintLayout positions the parts in pixels.
 */
final class HintPanels {
    // Entries of PuzzleAssets.hintImages.
    private static final int TAB_DIGITS = 0;
    private static final int HINT_TAB = 1;
    private static final int LOCKED_TAB = 2;
    private static final int TEXT_PANEL = 3;
    private static final int UNLOCK_PANEL = 4;
    private static final int NO_COINS_PANEL = 5;
    private static final int BACK_BUTTON = 6;
    private static final int LOCKED_PANEL = 7;

    // Indices into PuzzleScene.hintLayout. Entries 0 through 11 hold the
    // source rectangles {x, y, width, height} of the tab digits 1 to 3.
    private static final int TAB_X = 12;
    private static final int TAB_Y = 13;
    private static final int TAB_SPACING = 14;
    private static final int DIGIT_X = 15;
    private static final int DIGIT_Y = 16;
    private static final int PANEL_X = 17;
    private static final int PANEL_Y = 18;
    private static final int LOCKED_COINS_X = 19;
    private static final int LOCKED_COINS_Y = 20;
    private static final int TEXT_X = 21;
    private static final int TEXT_Y = 22;
    private static final int BACK_X = 23;
    private static final int BACK_Y_FROM_PANEL = 24;
    private static final int TAB_CURSOR_X = 25;
    private static final int TAB_CURSOR_Y = 26;
    private static final int BACK_CURSOR_X = 27;
    private static final int BACK_CURSOR_Y = 28;
    private static final int UNLOCK_COINS_X = 29;
    private static final int UNLOCK_COINS_Y = 30;

    /**
     * Palette entries for the three tabs. Only the last two colors differ.
     * They tint the first tab tan, the second green and the third teal.
     */
    private static final int[][] TAB_PALETTES = new int[][]{
        {
            Graphics.getColorOfRGB(0, 255, 0),
            Graphics.getColorOfRGB(218, 54, 65),
            Graphics.getColorOfRGB(225, 164, 153),
            Graphics.getColorOfRGB(48, 15, 5),
            Graphics.getColorOfRGB(91, 71, 49),
            Graphics.getColorOfRGB(254, 251, 227),
            Graphics.getColorOfRGB(227, 220, 178),
            Graphics.getColorOfRGB(149, 140, 107),
            Graphics.getColorOfRGB(240, 240, 192),
            Graphics.getColorOfRGB(187, 180, 128)
        },
        {
            Graphics.getColorOfRGB(0, 255, 0),
            Graphics.getColorOfRGB(218, 54, 65),
            Graphics.getColorOfRGB(225, 164, 153),
            Graphics.getColorOfRGB(48, 15, 5),
            Graphics.getColorOfRGB(91, 71, 49),
            Graphics.getColorOfRGB(254, 251, 227),
            Graphics.getColorOfRGB(227, 220, 178),
            Graphics.getColorOfRGB(149, 140, 107),
            Graphics.getColorOfRGB(216, 246, 205),
            Graphics.getColorOfRGB(145, 187, 128)
        },
        {
            Graphics.getColorOfRGB(0, 255, 0),
            Graphics.getColorOfRGB(218, 54, 65),
            Graphics.getColorOfRGB(225, 164, 153),
            Graphics.getColorOfRGB(48, 15, 5),
            Graphics.getColorOfRGB(91, 71, 49),
            Graphics.getColorOfRGB(254, 251, 227),
            Graphics.getColorOfRGB(227, 220, 178),
            Graphics.getColorOfRGB(149, 140, 107),
            Graphics.getColorOfRGB(205, 245, 227),
            Graphics.getColorOfRGB(128, 187, 160)
        }
    };

    /** "This hint is locked" panels with the remaining coin count. */
    private final ImageSprite[] lockedPanels;
    /** "View a new hint?" panels shown while the lock button is pressed. */
    private final ImageSprite[] unlockPanels;
    /** "No hint coins" panels. */
    private final ImageSprite[] noCoinPanels;
    /** Hint text panels. */
    private final ImageSprite[] textPanels;
    /** Remaining coins on the locked panel, then on the unlock panel. */
    private final BitmapNumber[] coinNumbers;
    private final ImageSprite backButton;

    /** Create the tabs, panels and back button in the original's order. */
    HintPanels(PuzzleAssets assets, int hintCoins) {
        int[] layout = PuzzleScene.hintLayout;
        PalettedImage[] images = assets.hintImages;
        ImageSprite[] hintTabs = createHintTabs(images[HINT_TAB], createTabDigits(images[TAB_DIGITS]));
        ImageSprite[] lockedTabs = createLockedTabs(images[LOCKED_TAB]);
        coinNumbers = new BitmapNumber[2];
        coinNumbers[0] = createCoinNumber(assets, hintCoins, LOCKED_COINS_X, LOCKED_COINS_Y);
        coinNumbers[1] = createCoinNumber(assets, hintCoins, UNLOCK_COINS_X, UNLOCK_COINS_Y);

        // Locked tabs 0 to 2 go to locked panels, 3 to 5 to the no-coin
        // panels and 6 to 8 to the unlock panels.
        lockedPanels = createPanels(images[LOCKED_PANEL], lockedTabs, 0);
        unlockPanels = createPanels(images[UNLOCK_PANEL], lockedTabs, 6);
        noCoinPanels = createPanels(images[NO_COINS_PANEL], lockedTabs, 3);
        MarkupText[] texts = new MarkupText[3];
        for (int hint = 0; hint < 3; hint++) {
            texts[hint] = MarkupText.create(assets.hintTexts[hint]);
        }

        for (int hint = 0; hint < 3; hint++) {
            texts[hint].setPosition(layout[TEXT_X], layout[TEXT_Y]);
        }

        textPanels = createPanels(images[TEXT_PANEL], hintTabs, 0);
        for (int hint = 0; hint < 3; hint++) {
            textPanels[hint].addChild(texts[hint]);
        }

        backButton = ImageSprite.create(images[BACK_BUTTON]);
        backButton.setPosition(layout[BACK_X], layout[PANEL_Y] + layout[BACK_Y_FROM_PANEL]);
    }

    private static ImageSprite[] createTabDigits(PalettedImage image) {
        int[] layout = PuzzleScene.hintLayout;
        ImageSprite[] digits = new ImageSprite[3];
        digits[0] = ImageSprite.create(image);
        digits[1] = ImageSprite.copyImagePlacement(digits[0]);
        digits[2] = ImageSprite.copyImagePlacement(digits[0]);
        for (int hint = 0; hint < 3; hint++) {
            int source = 4 * hint;
            digits[hint].setSourceRegion(layout[source], layout[source + 1], layout[source + 2], layout[source + 3]);
        }

        for (int hint = 0; hint < 3; hint++) {
            digits[hint].setVisible(true);
        }

        return digits;
    }

    /** Create the three "hint" tabs, each carrying its digit. */
    private static ImageSprite[] createHintTabs(PalettedImage image, ImageSprite[] digits) {
        int[] layout = PuzzleScene.hintLayout;
        ImageSprite[] tabs = new ImageSprite[3];
        for (int hint = 0; hint < 3; hint++) {
            if (hint == 0) {
                tabs[hint] = ImageSprite.createPaletted(image);
            } else {
                tabs[hint] = ImageSprite.copyImagePlacement(tabs[0]);
            }

            tabs[hint].setPaletteEntries(TAB_PALETTES[hint]);
        }

        for (int hint = 0; hint < 3; hint++) {
            tabs[hint].addChildAt(digits[hint], layout[DIGIT_X], layout[DIGIT_Y]);
        }

        for (int hint = 0; hint < 3; hint++) {
            tabs[hint].setPosition(layout[TAB_X] + layout[TAB_SPACING] * hint, layout[TAB_Y]);
        }

        return tabs;
    }

    /**
     * Create three sets of "locked" tabs. Tab {@code i} uses palette
     * {@code i % 3}.
     */
    private static ImageSprite[] createLockedTabs(PalettedImage image) {
        int[] layout = PuzzleScene.hintLayout;
        ImageSprite[] tabs = new ImageSprite[9];
        for (int index = 0; index < 9; index++) {
            if (index == 0) {
                tabs[index] = ImageSprite.createPaletted(image);
            } else {
                tabs[index] = ImageSprite.copyImagePlacement(tabs[0]);
            }

            tabs[index].setPaletteEntries(TAB_PALETTES[index % 3]);
        }

        for (int index = 0; index < 9; index++) {
            tabs[index].setPosition(layout[TAB_X] + layout[TAB_SPACING] * (index % 3), layout[TAB_Y]);
        }

        return tabs;
    }

    private static BitmapNumber createCoinNumber(PuzzleAssets assets, int hintCoins, int xEntry, int yEntry) {
        BitmapNumber number = assets.createHintCoinNumber(hintCoins, true);
        number.setAlignment(2);
        number.setPosition(PuzzleScene.hintLayout[xEntry], PuzzleScene.hintLayout[yEntry]);
        return number;
    }

    /** Create three panels. Panel {@code i} takes tab {@code firstTab + i}. */
    private static ImageSprite[] createPanels(PalettedImage image, ImageSprite[] tabs, int firstTab) {
        int x = PuzzleScene.hintLayout[PANEL_X];
        int y = PuzzleScene.hintLayout[PANEL_Y];
        ImageSprite[] panels = new ImageSprite[3];
        for (int hint = 0; hint < 3; hint++) {
            if (hint == 0) {
                panels[hint] = ImageSprite.createPaletted(image);
            } else {
                panels[hint] = ImageSprite.copyImagePlacement(panels[0]);
            }

            panels[hint].addChild(tabs[firstTab + hint]);
            panels[hint].setPosition(x, y);
            panels[hint].setPaletteEntries(TAB_PALETTES[hint]);
        }

        return panels;
    }

    /**
     * Add the buttons for the shown hint count, newest tab first.
     *
     * Below three hints the next tab is "lock", or "medal" without coins.
     * Unlocked tabs are "hint" buttons. The back button "ret" comes last.
     * Button columns follow the tab order.
     */
    void addButtons(PuzzleItemGroup screen, int shown, int hintCoins) {
        int[] layout = PuzzleScene.hintLayout;
        int cursorY = layout[TAB_CURSOR_Y];
        if (shown < 3) {
            int cursorX = layout[TAB_CURSOR_X] + layout[TAB_SPACING] * shown;
            if (hintCoins <= 0) {
                ImageSprite panel = noCoinPanels[shown];
                screen.addSpriteButton(panel, panel, panel, 0, 0, 2, cursorX, cursorY, shown, 0, "medal");
            } else {
                // Pressing the lock button shows the unlock question.
                lockedPanels[shown].addChild(coinNumbers[0]);
                unlockPanels[shown].addChild(coinNumbers[1]);
                ImageSprite locked = lockedPanels[shown];
                screen.addSpriteButton(
                    locked,
                    locked,
                    unlockPanels[shown],
                    0,
                    0,
                    2,
                    cursorX,
                    cursorY,
                    shown,
                    0,
                    "lock");
            }
        }

        for (int hint = shown - 1; hint >= 0; hint--) {
            int cursorX = layout[TAB_CURSOR_X] + layout[TAB_SPACING] * hint;
            ImageSprite panel = textPanels[hint];
            screen.addSpriteButton(panel, panel, panel, 0, 0, 2, cursorX, cursorY, hint, 0, "hint");
        }

        int backColumn = Math.min(shown + 1, 3);
        int backCursorX = layout[BACK_CURSOR_X];
        int backCursorY = layout[BACK_CURSOR_Y];
        screen.addSpriteButton(
            backButton,
            backButton,
            backButton,
            0,
            0,
            2,
            backCursorX,
            backCursorY,
            backColumn,
            0,
            "ret");
    }
}
