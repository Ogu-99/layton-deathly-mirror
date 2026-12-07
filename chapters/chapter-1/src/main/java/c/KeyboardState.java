package c;

import com.nttdocomo.ui.Graphics;

/** Controls, character tables and caret animation for the keyboard layouts. */
public abstract class KeyboardState extends DrawableNode {
    protected int maxLength = 8;
    protected String text;
    protected String submittedText;
    protected DrawableNode[] slotBackgrounds = new DrawableNode[4];
    protected DrawableNode[] images = new DrawableNode[17];
    protected DrawableNode[] highlights = new DrawableNode[8];
    protected DrawableNode[] characterLabels = new DrawableNode[this.maxLength];
    protected DrawableNode caret;
    protected DrawableNode messageText = null;

    // 0 is the character grid, 1 the action row and 2 the submit button.
    protected int focusArea;
    protected int[] selectedColumns = new int[3];
    protected int characterRow;

    // Layton and Luke in katakana. Name entry refuses these when reserved
    // name rejection is on.
    protected static final String[] RESERVED_NAMES = new String[]{"レイトン", "ルーク"};
    protected ResourceArchive resources = new ResourceArchive();

    // Character tables by layout, row and column. Tables 0..2 are the
    // name-entry layouts and tables 3..6 the answer layouts. The fullwidth
    // vertical bar marks a cell omitted from an answer layout. ENCODE_1 and
    // ENCODE_2 stand for a wave dash and a minus sign. KeyboardEditing
    // decodes them from Shift_JIS bytes.
    protected final String[][][] characterTables = new String[][][]{
        {
            {"あ", "か", "さ", "た", "な", "は", "ま", "や", "ら", "わ", "が", "ざ", "だ", "ば", "ぱ", "ゃ", "ぁ"},
            {"い", "き", "し", "ち", "に", "ひ", "み", "ゆ", "り", "を", "ぎ", "じ", "ぢ", "び", "ぴ", "ゅ", "ぃ"},
            {"う", "く", "す", "つ", "ぬ", "ふ", "む", "よ", "る", "ん", "ぐ", "ず", "づ", "ぶ", "ぷ", "ょ", "ぅ"},
            {"え", "け", "せ", "て", "ね", "へ", "め", "！", "れ", "ー", "げ", "ぜ", "で", "べ", "ぺ", "っ", "ぇ"},
            {"お", "こ", "そ", "と", "の", "ほ", "も", "？", "ろ", "ENCODE_1", "ご", "ぞ", "ど", "ぼ", "ぽ", "・", "ぉ"}
        },
        {
            {"ア", "カ", "サ", "タ", "ナ", "ハ", "マ", "ヤ", "ラ", "ワ", "ガ", "ザ", "ダ", "バ", "パ", "ャ", "ァ"},
            {"イ", "キ", "シ", "チ", "ニ", "ヒ", "ミ", "ユ", "リ", "ヲ", "ギ", "ジ", "ヂ", "ビ", "ピ", "ュ", "ィ"},
            {"ウ", "ク", "ス", "ツ", "ヌ", "フ", "ム", "ヨ", "ル", "ン", "グ", "ズ", "ヅ", "ブ", "プ", "ョ", "ゥ"},
            {"エ", "ケ", "セ", "テ", "ネ", "ヘ", "メ", "！", "レ", "ー", "ゲ", "ゼ", "デ", "ベ", "ペ", "ッ", "ェ"},
            {"オ", "コ", "ソ", "ト", "ノ", "ホ", "モ", "？", "ロ", "ENCODE_1", "ゴ", "ゾ", "ド", "ボ", "ポ", "ヴ", "ォ"}
        },
        {
            {"Ａ", "Ｂ", "Ｃ", "Ｄ", "Ｅ", "Ｆ", "Ｇ", "Ｈ", "Ｉ", "Ｊ", "Ｋ", "Ｌ", "Ｍ", "Ｎ", "Ｏ", "Ｐ", "Ｑ"},
            {"Ｒ", "Ｓ", "Ｔ", "Ｕ", "Ｖ", "Ｗ", "Ｘ", "Ｙ", "Ｚ", "．", "…", "「", "」", "（", "）", "‘", "’"},
            {"ａ", "ｂ", "ｃ", "ｄ", "ｅ", "ｆ", "ｇ", "ｈ", "ｉ", "ｊ", "ｋ", "ｌ", "ｍ", "ｎ", "ｏ", "ｐ", "ｑ"},
            {"ｒ", "ｓ", "ｔ", "ｕ", "ｖ", "ｗ", "ｘ", "ｙ", "ｚ", "＠", "☆", "○", "△", "□", "＃", "♭", "♪"},
            {"０", "１", "２", "３", "４", "５", "６", "７", "８", "９", "＋", "ENCODE_2", "×", "÷", "＝", "∞", "＆"}
        },
        {
            {"あ", "か", "さ", "た", "な", "は", "ま", "や", "ら", "わ", "が", "ざ", "だ", "ば", "ぱ", "ゃ", "ぁ"},
            {"い", "き", "し", "ち", "に", "ひ", "み", "ゆ", "り", "を", "ぎ", "じ", "ぢ", "び", "ぴ", "ゅ", "ぃ"},
            {"う", "く", "す", "つ", "ぬ", "ふ", "む", "よ", "る", "ん", "ぐ", "ず", "づ", "ぶ", "ぷ", "ょ", "ぅ"},
            {"え", "け", "せ", "て", "ね", "へ", "め", "｜", "れ", "｜", "げ", "ぜ", "で", "べ", "ぺ", "っ", "ぇ"},
            {"お", "こ", "そ", "と", "の", "ほ", "も", "｜", "ろ", "｜", "ご", "ぞ", "ど", "ぼ", "ぽ", "｜", "ぉ"}
        },
        {
            {"ア", "カ", "サ", "タ", "ナ", "ハ", "マ", "ヤ", "ラ", "ワ", "ガ", "ザ", "ダ", "バ", "パ", "ャ", "ァ"},
            {"イ", "キ", "シ", "チ", "ニ", "ヒ", "ミ", "ユ", "リ", "ヲ", "ギ", "ジ", "ヂ", "ビ", "ピ", "ュ", "ィ"},
            {"ウ", "ク", "ス", "ツ", "ヌ", "フ", "ム", "ヨ", "ル", "ン", "グ", "ズ", "ヅ", "ブ", "プ", "ョ", "ゥ"},
            {"エ", "ケ", "セ", "テ", "ネ", "ヘ", "メ", "｜", "レ", "｜", "ゲ", "ゼ", "デ", "ベ", "ペ", "ッ", "ェ"},
            {"オ", "コ", "ソ", "ト", "ノ", "ホ", "モ", "｜", "ロ", "｜", "ゴ", "ゾ", "ド", "ボ", "ポ", "ヴ", "ォ"}
        },
        {
            {"Ａ", "Ｂ", "Ｃ", "Ｄ", "Ｅ", "Ｆ", "Ｇ", "Ｈ", "Ｉ"},
            {"Ｊ", "Ｋ", "Ｌ", "Ｍ", "Ｎ", "Ｏ", "Ｐ", "Ｑ", "Ｒ"},
            {"Ｓ", "Ｔ", "Ｕ", "Ｖ", "Ｗ", "Ｘ", "Ｙ", "Ｚ"},
        },
        {{"０", "１", "２", "３", "４"}, {"５", "６", "７", "８", "９"}}
    };
    public int keyboardLayout;
    protected boolean allowLayoutSwitching;
    protected boolean rejectReservedNames;

    // 0 waits for the prompt, 1 accepts input and 2 shows a rejected name.
    protected int dialogState;
    protected boolean inputEnabled;

    // Per layout: pixel position of the first grid cell and the cell size.
    public final int[] gridX = new int[]{9, 9, 9, 9, 9, 39, 74};
    public final int[] gridY = new int[]{46, 46, 46, 61, 61, 65, 64};
    public final int[] cellWidth = new int[]{13, 13, 13, 13, 13, 18, 18};
    public final int[] cellHeight = new int[]{14, 14, 14, 14, 14, 18, 18};
    // Pixel positions of keyboard images. Rows 0..3 place the key faces of
    // layouts 0..2, 3..4, 5 and 6. Row 4 is the frame and rows 5..7 are the
    // layout buttons. Rows 8, 9 and 10 are space, delete and submit. Row 11
    // is delete in the answer layouts.
    public static final int[][] IMAGE_POSITIONS = new int[][]{
        {8, 45},
        {8, 60},
        {37, 64},
        {73, 64},
        {55, 14},
        {9, 121},
        {46, 121},
        {83, 121},
        {121, 121},
        {177, 121},
        {90, 153},
        {177, 160}
    };
    public static final int[][] MESSAGE_POSITIONS = new int[][]{{24, 58}};
    public static final int[][] MESSAGE_TEXT_POSITIONS = new int[][]{{41, 12}, {22, 20}};
    // Width and height in pixels of each highlight rectangle kind.
    public static final int[][] HIGHLIGHT_SIZES = new int[][]{{14, 15}, {37, 19}, {56, 19}, {62, 25}, {19, 19}};
    // Answer slot x positions for answer lengths 1..4.
    public static int[][] ANSWER_SLOT_X = new int[][]{{107}, {94, 121}, {80, 107, 134}, {67, 94, 121, 148}};
    public static int answerTextOffsetX = 6;
    public static int answerTextY = 28;
    public static int answerSlotY = 15;
    private int caretBlinkDraws = 0;

    @Override
    protected final void updateFade(Graphics graphics) {
        this.updateVisibility();
    }

    abstract void updateVisibility();

    // The keyboard node has no image. Its draw step updates the controls
    // before the child nodes draw.
    @Override
    protected final void draw(Graphics graphics, int parentX, int parentY) {
        this.updateControls();
    }

    protected abstract void updateControls();

    @Override
    public final int getWidth() {
        return 0;
    }

    @Override
    public final int getHeight() {
        return 0;
    }

    /** Attach an empty label at the player-name position for this slot. */
    public static void createCharacterLabel(KeyboardInput keyboard, int slot) {
        keyboard.characterLabels[slot] = TextLabel.create("", 0);
        keyboard.addChildAt(keyboard.characterLabels[slot], 65 + slot * 16, 18);
    }

    /** Attach the blinking underscore caret on the layout's text row. */
    public static void createCaret(KeyboardInput keyboard) {
        keyboard.caret = TextLabel.create("＿", 0);
        if (keyboard.keyboardLayout >= 3) {
            keyboard.addChildAt(keyboard.caret, 64, 30);
        } else {
            keyboard.addChildAt(keyboard.caret, 64, 18);
        }
    }

    /**
     * Move the caret to the next free slot and advance its blink cycle.
     *
     * A full answer keeps the caret on the last slot. The caret is visible
     * for 9 of every 21 draws.
     */
    public final void updateCaret() {
        int[][] slotPositions = new int[][]{{106}, {93, 120}, {79, 106, 133}, {66, 93, 120, 147}};
        int slot = this.text.length();
        if (slot >= this.maxLength) {
            slot = this.maxLength - 1;
        }

        this.caret.x = 64 + slot * 16;
        if (this.keyboardLayout >= 3) {
            this.caret.x = slotPositions[this.maxLength - 1][slot] + 14;
        }

        this.caretBlinkDraws++;
        if (this.caretBlinkDraws < 10) {
            ((TextLabel)this.caret).setText("＿");
        } else {
            if (this.caretBlinkDraws > 20) {
                this.caretBlinkDraws = 0;
            }

            ((TextLabel)this.caret).setText("");
        }
    }
}
