package c;

import com.nttdocomo.ui.Graphics;
import java.util.Vector;

/**
 * Paged dialogue with bracket tags, timed reveal and embedded commands.
 *
 * Tags: {@code [br]} line break, {@code [hr]} page break, {@code [end]}
 * stop drawing, {@code [l]}, {@code [c]} and {@code [r]} text alignment,
 * {@code [h=n]} line height in pixels and {@code [r=n]} right edge x.
 * {@code [rgb=r,g,b]} sets the text color and {@code [sdw=r,g,b]} starts a
 * shadow that {@code [/sdw]} ends. {@code [msg=n]} reveals one character
 * every n draws. {@code [cmd=id,count,...]} pauses for the scene and
 * {@code [scd=id,count,...]} plays or stops a sound.
 *
 * The page index and most layout fields are static. Setting the text or
 * resetting a page on one instance changes them for every instance.
 * A scene calls {@link #advance} after user input.
 */
public final class MarkupText extends DrawableNode {
    Vector<String> tokens;
    /** Whether the last draw found no page break after the current page. */
    public boolean lastPage;
    Vector<Integer> completedCommands;
    Vector<Integer> completedSoundCommands;
    int pendingCommandId;
    String[] pendingCommand = null;
    /** Page being shown, counted from zero. Shared by all instances. */
    static int pageIndex;
    // Anchor x for left, center and right text. Drawing sets the left anchor
    // to the node x. A [r=n] tag changes the others and they persist.
    static final int[] alignmentX = {0, 120, 240};
    static int alignment = 0;
    static int lineHeight = 14;
    // Counts [br] tokens in setText. Nothing reads it.
    static int lineBreakCount;
    static boolean shadowEnabled = false;
    static int shadowColor = -1;
    static int textColor = -1;
    boolean typewriterEnabled;
    // Revealed characters not yet used up while drawing the current page.
    static int remainingCharacters = 0;
    int revealedCharacters = 0;
    int drawnCharacters = 0;
    int commandCharacterOffset = 0;
    static int revealCountdown = 0;
    // Draws between revealed characters. The default is 10.
    static int revealInterval = 10;

    // The original uses this large count as its fully-revealed marker.
    static final int FULLY_REVEALED = 100000;

    private void resetText() {
        if (tokens == null) {
            tokens = new Vector<>();
        } else {
            tokens.clear();
        }

        resetPage();
        pageIndex = 0;
        shadowEnabled = false;
        shadowColor = -1;
        textColor = -1;
    }

    /**
     * Replace the markup and reset the shared page cursor.
     *
     * Text after the last closing bracket is dropped. Text with no tag is
     * dropped entirely. The caller must supply complete bracket pairs.
     * An opening bracket without a closing one makes this call loop and
     * add tokens until memory runs out.
     */
    public void setText(String text) {
        int length = text.length();
        resetText();
        int start = 0;
        int end = 0;
        do {
            start = end;
            end = text.indexOf("[", start);
            if (end - start >= 0) {
                if (end != start) {
                    tokens.add(text.substring(start, end));
                }
                start = end;
                end = text.indexOf("]", start) + 1;
            }

            if (end - start >= 1) {
                tokens.add(text.substring(start, end));
                if (tokens.lastElement().indexOf("[br]") != -1) {
                    lineBreakCount++;
                }
            }
        } while (start < length && start != -1 && end != -1 && end - start != 0);
    }

    /** Create text and reset the shared page cursor to its first page. */
    public static MarkupText create(String text) {
        return new MarkupText(text);
    }

    private MarkupText(String text) {
        setText(text);
    }

    /** Create text without markup. Call {@link #setText} before drawing. */
    public MarkupText() {
    }

    @Override
    protected void draw(Graphics graphics, int parentX, int parentY) {
        MarkupPainter.draw(this, graphics, parentX, parentY);
    }

    /**
     * Return the live command argument array, or null if none is pending.
     *
     * Drawing stops at a new {@code [cmd=id,count,...]} tag. The array holds
     * the count arguments without the id. The scene handles them and calls
     * {@link #advance} to acknowledge the command.
     */
    public String[] getPendingCommand() {
        return pendingCommand;
    }

    private void acknowledgeCommand() {
        pendingCommandId = -1;
        pendingCommand = null;
        revealedCharacters = commandCharacterOffset;
    }

    /**
     * Acknowledge a command, finish timed reveal or advance to the next page.
     *
     * Each call does only the first of these steps that applies. Moving to
     * the next page resets the page state. Return false when the last page
     * is showing and no command or reveal is left to handle.
     */
    public boolean advance() {
        if (pendingCommand != null) {
            acknowledgeCommand();
        } else if (typewriterEnabled && revealedCharacters < FULLY_REVEALED) {
            revealedCharacters = FULLY_REVEALED;
        } else {
            if (lastPage) {
                return false;
            }

            pageIndex++;
            resetPage();
        }

        return true;
    }

    /**
     * Return true only after timed reveal finishes with no command pending.
     *
     * A page without a {@code [msg=n]} tag always returns false.
     */
    public boolean isRevealComplete() {
        return typewriterEnabled && pendingCommand == null && revealedCharacters >= FULLY_REVEALED;
    }

    /**
     * Reset per-page progress without changing the shared page index.
     *
     * Also resets the shared alignment, line height and reveal interval.
     */
    public void resetPage() {
        lastPage = false;
        if (completedCommands == null) {
            completedCommands = new Vector<>();
        } else {
            completedCommands.clear();
        }
        completedCommands.add(-1);
        if (completedSoundCommands == null) {
            completedSoundCommands = new Vector<>();
        } else {
            completedSoundCommands.clear();
        }
        completedSoundCommands.add(-1);
        pendingCommandId = -1;
        pendingCommand = null;
        alignment = 0;
        lineHeight = 14;
        lineBreakCount = 0;
        typewriterEnabled = false;
        remainingCharacters = 0;
        revealedCharacters = 0;
        drawnCharacters = 0;
        revealInterval = 10;
    }

    // Draw a line whose top edge is at y. The x position is the left edge,
    // center or right edge of the text for alignment 0, 1 or 2.
    static void drawAligned(Graphics graphics, String text, int x, int y, int alignment) {
        y += GameCanvas.font.getAscent();
        if (alignment == 1) {
            x -= GameCanvas.font.getBBoxWidth(text) / 2;
        } else if (alignment == 2) {
            x -= GameCanvas.font.getBBoxWidth(text);
        }

        graphics.drawString(text, x, y);
    }

    @Override
    public int getWidth() {
        return 0;
    }

    @Override
    public int getHeight() {
        return 0;
    }

    /**
     * Advance the fade by changing visibility instead of alpha.
     *
     * A fade-out hides the text on its first update. A fade-in shows it
     * one update after the frame count is reached.
     */
    @Override
    protected void updateFade(Graphics graphics) {
        if (fadeState == 0) {
            return;
        }

        if (fadeState == 1) {
            visible = false;
            fadeState = 2;
        } else if (fadeState == 2) {
            fadeState = 0;
        } else if (fadeState == 3) {
            if (++fadeFrame == fadeFrames) {
                fadeState = 4;
            }
        } else if (fadeState == 4) {
            visible = true;
            fadeState = 0;
        }
    }
}
