package scene;

import c.AudioPlayer;
import c.DrawableNode;
import c.GameCanvas;
import c.GameScene;
import c.ImageSprite;
import c.MarkupText;
import c.ResourceArchive;
import c.SceneGraph;
import com.nttdocomo.ui.Display;
import com.nttdocomo.ui.Graphics;

/**
 * The list of the five mystery memos shown on {@code bg_suiri.gif}.
 *
 * The screen title is probably "すいりメッセージ" (rough English: deduction
 * messages). The source of that title is unconfirmed.
 *
 * Each memo shows one of three messages from {@code memo.dat}. The memo's
 * progress selects the undiscovered, discovered or solved message. The
 * screen has no selection. Confirm or the 2 key closes it.
 */
public final class MemoListScene implements GameScene {
    /** Opened from the title menu. Memo progress comes from the save header. */
    private static final int OPENED_FROM_TITLE = 0;
    /** Opened from the bag menu. Leaving returns there. */
    private static final int OPENED_FROM_BAG = 1;

    private static final int STATE_FADING_IN = 0;
    private static final int STATE_SHOWING = 1;
    private static final int STATE_LEAVING = 99;

    private static final int MEMO_COUNT = 5;
    /**
     * The number of messages in {@code memo.dat}.
     *
     * Entries 1 to 5 hold progress 0 for memos 1 to 5. Entries 6 to 10 hold
     * progress 1 and entries 11 to 15 hold progress 2.
     */
    private static final int MESSAGE_COUNT = 15;

    /** The bag menu shows a "NEW" marker while this story flag is set. */
    private static final int NEW_MEMO_STORY_FLAG = 100;

    /** Pixel positions of the memo messages on the background. */
    private static final int[][] MESSAGE_POSITIONS = new int[][]{{16, 31}, {16, 60}, {16, 89}, {16, 118}, {16, 147}};

    private static final MemoListScene INSTANCE = new MemoListScene();

    /** Either {@link #OPENED_FROM_TITLE} or {@link #OPENED_FROM_BAG}. */
    private static int openedFrom;

    private int state;
    /** Message text with control tags and its {@code [end]} tag. */
    private String[] messages;
    /** Progress of memos 1 to 5: 0 undiscovered, 1 discovered, 2 solved. */
    private int[] memoProgress;
    private ResourceArchive resources;
    private DrawableNode background;
    private DrawableNode cursor;
    private DrawableNode backLabel;
    private DrawableNode backHighlight;
    private final DrawableNode[] messageTexts = new DrawableNode[MEMO_COUNT];

    private MemoListScene() {
    }

    /**
     * Return the shared scene configured for its caller.
     *
     * @param mode 0 when opened from the title menu or 1 from the bag menu.
     *     Mode 0 returns to the title. Mode 1 returns to the bag menu and
     *     clears the bag's "NEW" marker for memos.
     */
    public static MemoListScene prepare(int mode) {
        openedFrom = mode;
        return INSTANCE;
    }

    @Override
    public void enter(GameCanvas canvas) {
        SceneGraph graph = canvas.sceneGraph;
        resources = new ResourceArchive();
        canvas.setBackground(Graphics.getColorOfRGB(0, 0, 0));
        memoProgress = new int[MEMO_COUNT];
        if (openedFrom == OPENED_FROM_TITLE) {
            canvas.saveData.loadMemoProgressFromHeader();
        }

        for (int memo = 0; memo < MEMO_COUNT; memo++) {
            memoProgress[memo] = canvas.saveData.getMemoProgress(memo + 1);
        }

        String[] resourceNames = new String[]{"bg_suiri.gif", "memo.dat"};
        if (!resources.load(resourceNames)) {
            state = STATE_LEAVING;
            return;
        }

        state = STATE_FADING_IN;
        parseMessages();
        buildScreen(graph);
        graph.startFade(1);
    }

    private void buildScreen(SceneGraph graph) {
        background = ImageSprite.create(resources.image("bg_suiri.gif"));
        graph.addChildAt(background, (240 - background.getWidth()) / 2, 0);
        ImageSprite cursorSprite = ImageSprite.create(GameCanvas.commonResources.image("i_cur.gif"));
        cursorSprite.setFlipMode(5);
        cursor = cursorSprite;
        background.addChildAt(cursor, 180, 175);

        // i_back.gif holds the "2.もどる" (2: back) label and its highlight.
        // The highlight is added first so that it draws behind the label.
        ImageSprite label = ImageSprite.create(GameCanvas.commonResources.image("i_back.gif"));
        ImageSprite highlight = ImageSprite.copyImagePlacement(label);
        label.setSourceRegion(0, 0, 40, 15);
        highlight.setSourceRegion(40, 0, 40, 15);
        backLabel = label;
        backHighlight = highlight;
        background.addChildAt(backHighlight, 190, 175);
        background.addChildAt(backLabel, 190, 175);

        for (int memo = 0; memo < MEMO_COUNT; memo++) {
            String message = messages[memo + memoProgress[memo] * MEMO_COUNT];
            messageTexts[memo] = MarkupText.create(message);
            background.addChildAt(messageTexts[memo], MESSAGE_POSITIONS[memo][0], MESSAGE_POSITIONS[memo][1]);
        }
    }

    @Override
    public boolean update(GameCanvas canvas) {
        SceneGraph graph = canvas.sceneGraph;
        switch (state) {
            case STATE_FADING_IN:
                if (graph.fadeState == 0) {
                    state = STATE_SHOWING;
                }
                break;
            case STATE_SHOWING:
                updateShowing(canvas, graph);
                break;
            case STATE_LEAVING:
                if (graph.fadeState == 2) {
                    queueReturnScene(canvas);
                }
                break;
            default:
                break;
        }

        return true;
    }

    private void updateShowing(GameCanvas canvas, SceneGraph graph) {
        // Fade in again if a fade-out has completed.
        if (graph.fadeState == 2) {
            graph.startFade(1);
        }

        boolean closing = false;
        if (graph.fadeState == 0) {
            if (canvas.wasKeyPressed(1 << Display.KEY_SELECT)) {
                AudioPlayer.play(1, GameCanvas.commonResources.sound("se_004.mld"), 100, 0);
                closing = true;
            }

            // Pressing both keys plays the sound twice.
            if (canvas.wasKeyPressed(1 << Display.KEY_2)) {
                AudioPlayer.play(1, GameCanvas.commonResources.sound("se_004.mld"), 100, 0);
                closing = true;
            }
        }

        if (closing) {
            // Shift the back button two pixels to show it pressed.
            backLabel.setPosition(192, 177);
            backHighlight.setPosition(192, 177);
            state = STATE_LEAVING;
            graph.startFade(0);
        }
    }

    private void queueReturnScene(GameCanvas canvas) {
        if (openedFrom == OPENED_FROM_BAG) {
            canvas.gameState.setStoryFlag(NEW_MEMO_STORY_FLAG, false);
            canvas.queueScene(BagMenuScene.getInstance());
        } else if (openedFrom == OPENED_FROM_TITLE) {
            canvas.queueScene(TitleScene.getInstance());
        }
    }

    /**
     * Read the fifteen messages in {@code memo.dat}.
     *
     * Each entry is "[TITLE-n]", CR LF, a title line, CR LF, "[MSG]", CR LF
     * and the message through its "[end]" tag. Entry n is stored at index
     * n - 1. Titles are not displayed and are not kept. The bytes use the
     * platform default charset. A malformed file throws an unchecked
     * exception from the string operations.
     */
    private void parseMessages() {
        String text = new String(resources.data("memo.dat"));
        messages = new String[MESSAGE_COUNT];
        int searchStart = 0;
        for (int entry = 0; entry < MESSAGE_COUNT; entry++) {
            int numberStart = text.indexOf("[TITLE-", searchStart) + "[TITLE-".length();
            int numberEnd = text.indexOf("]", numberStart);
            String number = text.substring(numberStart, numberEnd);
            int entryNumber = Integer.parseInt(number);

            // Skip the number, "]" and CR LF.
            int titleStart = numberStart + number.length() + 3;
            int titleEnd = text.indexOf("\r\n", titleStart);
            String title = text.substring(titleStart, titleEnd);

            // Skip the title, CR LF, "[MSG]" and CR LF.
            int messageStart = titleStart + title.length() + 9;
            int endTag = text.indexOf("[end]", messageStart);
            messages[entryNumber - 1] = text.substring(messageStart, endTag + "[end]".length());
            searchStart = endTag + 2;
        }
    }

    @Override
    public void leave(GameCanvas canvas) {
        for (int memo = MEMO_COUNT - 1; memo >= 0; memo--) {
            detach(messageTexts[memo]);
            messageTexts[memo] = null;
        }

        detach(backHighlight);
        detach(backLabel);
        detach(cursor);
        detach(background);
        backHighlight = null;
        backLabel = null;
        cursor = null;
        background = null;
        memoProgress = null;
        messages = null;

        try {
            resources.release();
        } catch (Exception ignored) {
            // The original ignores every release failure here.
        }

        resources = null;
    }

    private static void detach(DrawableNode node) {
        if (node != null) {
            node.detach();
        }
    }
}
