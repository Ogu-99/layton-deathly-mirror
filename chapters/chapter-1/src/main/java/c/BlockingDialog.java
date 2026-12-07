package c;

import com.nttdocomo.opt.ui.Graphics2;
import com.nttdocomo.ui.Canvas;
import com.nttdocomo.ui.Display;
import com.nttdocomo.ui.Font;
import com.nttdocomo.ui.Graphics;
import com.nttdocomo.ui.Image;

/**
 * A modal dialog drawn directly on the current canvas.
 *
 * The dialog blocks the calling thread and polls the keypad itself. While
 * it is open the canvas ignores key events. It saves the 240 by 240 screen
 * first and restores it on close.
 *
 * This belongs to the mobile-site library. Nothing in chapter 1 opens it.
 */
final class BlockingDialog {
    private static final Font DIALOG_FONT = Font.getFont(1896875008);
    // Bit 0 is set while a dialog owns the canvas.
    private static int modalFlags = 0;
    private static final int BLACK = Graphics.getColorOfRGB(0, 0, 0);
    private static final int WHITE = Graphics.getColorOfRGB(255, 255, 255);
    private static final int GRAY = Graphics.getColorOfRGB(128, 128, 128);
    private static final int LIGHT_GRAY = Graphics.getColorOfRGB(176, 176, 176);
    private static final int YELLOW = Graphics.getColorOfRGB(255, 255, 0);
    // Screen contents behind the outermost dialog.
    private static Image savedScreen;
    private static int savedScreenDepth;

    private BlockingDialog() {
    }

    static boolean isOpen() {
        return modalFlags != 0;
    }

    /**
     * Show a blocking dialog over the current screen and return a choice.
     *
     * The dialog polls the keypad on this thread until Select is pressed
     * and released. Up and Down move the highlight and stop at the ends.
     * Holding either key repeats the move on every poll. A null choice
     * array shows one "O  K" button. Return the selected index.
     */
    static int show(String title, String message, String[] choices) {
        modalFlags |= 1;
        if (choices == null) {
            choices = new String[1];
            choices[0] = "O  K";
        }

        Canvas canvas = (Canvas)Display.getCurrent();
        Graphics graphics = canvas.getGraphics();
        saveScreen(graphics);
        graphics.setFont(DIALOG_FONT);
        graphics.lock();
        drawDialogPanel(graphics, title, message);
        graphics.unlock(false);
        int selected = 0;

        // DoJa key masks: 131072 is Up, 524288 is Down and 1048576 is Select.
        while (true) {
            drawDialogChoices(graphics, choices, selected);
            int keys = waitForKeys(canvas);
            if ((keys & 1048576) != 0) {
                while (canvas.getKeypadState() != 0) {
                    sleepMillis(10);
                }

                restoreScreen(graphics);
                modalFlags ^= 1;
                return selected;
            }

            if ((keys & 131072) != 0) {
                selected--;
            } else if ((keys & 524288) != 0) {
                selected++;
            }

            if (selected < 0) {
                selected = 0;
            }

            if (selected >= choices.length) {
                selected = choices.length - 1;
            }
        }
    }

    private static void drawDialogPanel(Graphics graphics, String title, String message) {
        graphics.drawImage(savedScreen, 0, 0);

        // Phones without Graphics2 blending get an opaque panel.
        try {
            Graphics2 blended = (Graphics2)graphics.copy();
            blended.setRenderMode(1, 200, 55);
            blended.setColor(BLACK);
            blended.fillRect(20, 10, 200, 220);
        } catch (Exception unsupported) {
            graphics.setColor(BLACK);
            graphics.fillRect(20, 10, 200, 220);
        }

        graphics.setColor(LIGHT_GRAY);
        graphics.drawRect(20, 10, 199, 219);
        graphics.setColor(GRAY);
        graphics.fillRect(22, 12, 196, DIALOG_FONT.getHeight() + 2);
        graphics.setColor(WHITE);
        graphics.drawString(title, 120 - DIALOG_FONT.stringWidth(title) / 2, 13 + DIALOG_FONT.getAscent());
        drawWrappedText(graphics, DIALOG_FONT, message, 28, 38, 184, 240);
    }

    /**
     * Draw the buttons in a column above y 219. The selected one is yellow.
     */
    private static void drawDialogChoices(Graphics graphics, String[] choices, int selected) {
        graphics.lock();
        for (int index = 0; index < choices.length; index++) {
            int y = 220 + (index - choices.length) * (DIALOG_FONT.getHeight() + 5);
            graphics.setColor(index == selected ? YELLOW : GRAY);
            graphics.fillRect(60, y, 120, DIALOG_FONT.getHeight() + 4);
            graphics.setColor(index == selected ? BLACK : WHITE);
            int x = 120 - DIALOG_FONT.stringWidth(choices[index]) / 2;
            graphics.drawString(choices[index], x, y + DIALOG_FONT.getAscent() + 1);
        }

        graphics.unlock(false);
    }

    /** Sleep in 10 ms steps until a key is held. Return the keypad bits. */
    private static int waitForKeys(Canvas canvas) {
        int keys = canvas.getKeypadState();
        while (keys == 0) {
            sleepMillis(10);
            keys = canvas.getKeypadState();
        }

        return keys;
    }

    /**
     * Draw text wrapped to a width in pixels, clipped to a rectangle.
     *
     * Lines advance by the font height plus two pixels. The clip is cleared
     * afterward.
     */
    private static void drawWrappedText(
        Graphics graphics,
        Font font,
        String text,
        int x,
        int y,
        int width,
        int height
    ) {
        graphics.clipRect(x, y, width, height);
        graphics.setFont(font);
        int lineStart = 0;

        while (lineStart < text.length()) {
            int lineEnd = font.getLineBreak(text, lineStart, text.length() - lineStart, width);
            graphics.drawString(text.substring(lineStart, lineEnd), x, y + font.getAscent());
            y += font.getHeight() + 2;
            lineStart = lineEnd;
        }

        graphics.clearClip();
    }

    private static void sleepMillis(int durationMillis) {
        try {
            Thread.sleep(durationMillis);
        } catch (Exception ignored) {
            // An interrupted wait only shortens the keypad polling interval.
        }
    }

    /**
     * Copy the 240 by 240 screen before the outermost dialog draws.
     *
     * Nested calls only count the depth. A failed copy saves a 1 by 1 image.
     */
    private static void saveScreen(Graphics graphics) {
        savedScreenDepth++;
        if (savedScreen != null) {
            return;
        }

        try {
            System.gc();
            int[] pixels = new int[57600];
            graphics.getPixels(0, 0, 240, 240, pixels, 0);
            savedScreen = Image.createImage(240, 240);
            Graphics copy = savedScreen.getGraphics();
            copy.lock();
            copy.setPixels(0, 0, 240, 240, pixels, 0);
            copy.unlock(false);
            System.gc();
        } catch (Exception failure) {
            savedScreen = Image.createImage(1, 1);
        }
    }

    /** Redraw and dispose the saved screen when the outermost dialog closes. */
    private static void restoreScreen(Graphics graphics) {
        savedScreenDepth--;
        if (savedScreenDepth > 0) {
            return;
        }

        savedScreenDepth = 0;
        graphics.drawImage(savedScreen, 0, 0);
        savedScreen.dispose();
        savedScreen = null;
        System.gc();
    }
}
