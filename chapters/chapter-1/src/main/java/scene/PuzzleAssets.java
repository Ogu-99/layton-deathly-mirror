package scene;

import c.BitmapNumber;
import com.nttdocomo.ui.Image;
import com.nttdocomo.ui.PalettedImage;
import nazo.PuzzleArchive;

/**
 * Texts and images that the common puzzle screens read from the archives.
 *
 * Most images are borrowed from the archives. PuzzleScene releases the
 * archives first. disposeImages then disposes the borrowed images a second
 * time, as the original does. The hint background is the only image that
 * the scene creates itself.
 */
final class PuzzleAssets {
    // Rows of PuzzleScene.digitFonts. Each row has its own digit image.
    static final int TITLE_FONT = 0;
    static final int LARGE_REWARD_FONT = 1;
    static final int REWARD_FONT = 2;
    static final int SMALL_FONT = 3;
    static final int HEADER_FONT = 4;
    static final int TOTAL_FONT = 5;

    /** The digitImages entry for each font row. No row uses entry 5. */
    private static final int[] FONT_IMAGES = new int[]{0, 6, 1, 3, 4, 2};

    String title = "";
    String questionText = "";
    final String[] hintTexts = new String[]{"", "", ""};
    /** Explanation after a correct answer, then the incorrect-answer text. */
    final String[] resultTexts = new String[]{"", ""};

    /** Object index of the answer menu in the common archive. */
    int answerMenuIndex;
    /**
     * Puzzle archive image shown before the answer explanation. The solved
     * menu can show it again.
     */
    Image answerImage;

    /** Digit sheets. FONT_IMAGES maps each font row to an entry. */
    Image[] digitImages;
    /** Background of the "puzzle!" title card. */
    Image titleCardImage;
    /** Background of the page that shows the puzzle's picarat value. */
    Image rewardPageImage;
    /** Background of the question page with the header bar. */
    Image questionPageImage;
    /** Star drawn on the hint button for each used hint. */
    Image hintMarkerImage;
    /** Answer explanation, incorrect answer and earned picarat backgrounds. */
    Image[] resultPageImages;
    /** Opaque hint screen backdrop. PuzzleHints creates it on first use. */
    Image hintBackground;
    /** Hint tabs, panels and the back button. HintPanels names the entries. */
    PalettedImage[] hintImages;

    /** Copy the title, question, hint and result texts from the archive. */
    void readTexts(PuzzleArchive puzzleArchive) {
        String[] texts = puzzleArchive.stringValues;
        title = texts[0];
        questionText = texts[1];
        hintTexts[0] = texts[2];
        hintTexts[1] = texts[3];
        hintTexts[2] = texts[4];
        resultTexts[0] = texts[5];
        resultTexts[1] = texts[6];
    }

    void clearTexts() {
        title = "";
        questionText = "";
        hintTexts[0] = "";
        hintTexts[1] = "";
        hintTexts[2] = "";
        resultTexts[0] = "";
        resultTexts[1] = "";
    }

    /** Look up the common images through the common int table. */
    void loadImages(PuzzleArchive common) {
        int[] table = common.intValues;
        digitImages = new Image[7];
        digitImages[0] = common.imageAt(table[1]);
        digitImages[3] = common.imageAt(table[2]);
        digitImages[4] = common.imageAt(table[3]);
        digitImages[5] = common.imageAt(table[4]);
        digitImages[1] = common.imageAt(table[5]);
        digitImages[2] = common.imageAt(table[6]);
        digitImages[6] = common.imageAt(table[7]);
        rewardPageImage = common.imageAt(table[8]);
        questionPageImage = common.imageAt(table[9]);
        titleCardImage = common.imageAt(table[10]);
        hintMarkerImage = common.imageAt(table[12]);
        resultPageImages = new Image[3];
        resultPageImages[0] = common.imageAt(table[13]);
        resultPageImages[1] = common.imageAt(table[14]);
        resultPageImages[2] = common.imageAt(table[28]);
        hintImages = new PalettedImage[8];
        for (int index = 0; index < 7; index++) {
            hintImages[index] = common.palettedImageAt(table[15 + index]);
        }

        hintImages[7] = common.palettedImageAt(table[29]);
    }

    /** Dispose every image this object holds and drop the references. */
    void disposeImages() {
        digitImages = disposeAll(digitImages);
        titleCardImage = dispose(titleCardImage);
        rewardPageImage = dispose(rewardPageImage);
        questionPageImage = dispose(questionPageImage);
        hintMarkerImage = dispose(hintMarkerImage);
        answerImage = dispose(answerImage);
        resultPageImages = disposeAll(resultPageImages);
        hintBackground = dispose(hintBackground);
        for (int index = 0; index < hintImages.length; index++) {
            if (hintImages[index] != null) {
                hintImages[index].dispose();
                hintImages[index] = null;
            }
        }

        hintImages = null;
    }

    /** Create a number from an int with no extra gap between digits. */
    BitmapNumber createNumber(int font, int value) {
        int[] metrics = PuzzleScene.digitFonts[font];
        Image image = digitImages[FONT_IMAGES[font]];
        return BitmapNumber.create(image, metrics[0], metrics[1], metrics[2], value);
    }

    /** Create a number from text with no extra gap between digits. */
    BitmapNumber createNumber(int font, String text) {
        int[] metrics = PuzzleScene.digitFonts[font];
        Image image = digitImages[FONT_IMAGES[font]];
        return BitmapNumber.create(image, metrics[0], metrics[1], metrics[2], text);
    }

    /** Create a number from text using the font row's extra gap. */
    BitmapNumber createSpacedNumber(int font, String text) {
        int[] metrics = PuzzleScene.digitFonts[font];
        Image image = digitImages[FONT_IMAGES[font]];
        return BitmapNumber.create(image, metrics[0], metrics[1], metrics[2], text, metrics[3]);
    }

    /** Create a hint coin count for a page header or for a hint panel. */
    BitmapNumber createHintCoinNumber(int hintCoins, boolean hintPanel) {
        if (hintPanel) {
            return createNumber(SMALL_FONT, hintCoins);
        }

        return createNumber(HEADER_FONT, hintCoins);
    }

    /** Dispose each image. Return null for the caller's field. */
    private static Image[] disposeAll(Image[] images) {
        if (images != null) {
            for (int index = 0; index < images.length; index++) {
                dispose(images[index]);
            }
        }

        return null;
    }

    /** Dispose an image if present. Return null for the caller's field. */
    private static Image dispose(Image image) {
        if (image != null) {
            image.dispose();
        }

        return null;
    }
}
