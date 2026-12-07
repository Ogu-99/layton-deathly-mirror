package c;

import com.nttdocomo.ui.Graphics;

/**
 * Draws the current page of a {@link MarkupText}.
 *
 * One painter lasts for one draw call and holds the pen position. Layout
 * settings and reveal counters stay in static fields of {@link MarkupText}.
 */
final class MarkupPainter {
    private final MarkupText text;
    private final Graphics graphics;
    private int y;
    // Pixel offset of the next run from the alignment anchor. A line break
    // resets it. A plain run sets it to that run's width. A run after a
    // color, shadow or command tag adds to it instead.
    private int penX;
    private boolean appendWidth;

    private MarkupPainter(MarkupText text, Graphics graphics) {
        this.text = text;
        this.graphics = graphics;
        this.y = text.y;
    }

    /**
     * Draw the page selected by the shared page index.
     *
     * Drawing stops at an {@code [end]} tag, a pending command or the
     * first run that is only partly revealed. A new {@code [scd=...]} sound tag
     * also stops it for one draw. Each call advances the reveal countdown.
     * The call sets the last-page flag and the drawn-character count. It
     * resets the graphics origin and clip when it finishes.
     */
    static void draw(MarkupText text, Graphics graphics, int parentX, int parentY) {
        new MarkupPainter(text, graphics).drawPage(parentX, parentY);
    }

    private void drawPage(int parentX, int parentY) {
        graphics.setFont(GameCanvas.font);
        MarkupText.lineHeight = GameCanvas.font.getHeight() + 1;
        text.lastPage = false;
        MarkupText.alignment = 0;
        text.drawnCharacters = 0;
        MarkupText.alignmentX[0] = text.x;
        int start = 0;
        for (int page = 0; page < MarkupText.pageIndex; page++) {
            start = text.tokens.indexOf("[hr]", start) + 1;
        }
        int end = text.tokens.indexOf("[hr]", start);
        if (end == -1) {
            end = text.tokens.size();
            text.lastPage = true;
        }

        // One more character appears each time the countdown runs out.
        if (text.typewriterEnabled && --MarkupText.revealCountdown <= 0) {
            MarkupText.revealCountdown = MarkupText.revealInterval;
            text.revealedCharacters++;
        }

        MarkupText.textColor = Graphics.getColorOfRGB(0, 0, 0);
        graphics.setColor(MarkupText.textColor);
        MarkupText.shadowColor = -1;
        MarkupText.shadowEnabled = false;
        graphics.setOrigin(parentX, parentY);
        MarkupText.remainingCharacters = text.revealedCharacters;
        for (int index = start; index != end; index++) {
            if (drawToken(text.tokens.elementAt(index), index)) {
                break;
            }
        }

        // Leftover characters mean no run was cut short. The reveal is done.
        if (text.typewriterEnabled && MarkupText.remainingCharacters >= 1) {
            text.revealedCharacters = MarkupText.FULLY_REVEALED;
        }
        graphics.clearClip();
        graphics.setOrigin(0, 0);
    }

    private boolean drawToken(String token, int index) {
        if (token.equals("[br]")) {
            y += MarkupText.lineHeight;
            penX = 0;
        } else if (token.equals("[l]")) {
            MarkupText.alignment = 0;
        } else if (token.equals("[end]")) {
            return true;
        } else if (token.equals("[c]")) {
            MarkupText.alignment = 1;
        } else if (token.equals("[r]")) {
            MarkupText.alignment = 2;
        } else if (token.equals("[/sdw]")) {
            MarkupText.shadowColor = -1;
            MarkupText.shadowEnabled = false;
        } else if (token.indexOf("[cmd=") != -1) {
            appendWidth = true;
            return MarkupCommands.command(text, graphics, token, index);
        } else if (token.indexOf("[scd=") != -1) {
            appendWidth = true;
            return MarkupCommands.sound(text, graphics, token, index);
        } else if (token.indexOf("[msg=") != -1) {
            MarkupText.revealInterval = number(token, 5);
            if (!text.typewriterEnabled) {
                MarkupText.revealCountdown = MarkupText.revealInterval;
                text.typewriterEnabled = true;
                text.revealedCharacters = 0;
            }
        } else if (token.indexOf("[h=") != -1) {
            MarkupText.lineHeight = number(token, 3);
        } else if (token.indexOf("[r=") != -1) {
            MarkupText.alignmentX[2] = number(token, 3);
            MarkupText.alignmentX[1] = MarkupText.alignmentX[2] / 2;
        } else if (token.indexOf("[rgb=") != -1) {
            appendWidth = true;
            MarkupText.textColor = MarkupCommands.color(graphics, token, index);
            graphics.setColor(MarkupText.textColor);
        } else if (token.indexOf("[sdw=") != -1) {
            appendWidth = true;
            MarkupText.shadowColor = MarkupCommands.color(graphics, token, index);
            MarkupText.shadowEnabled = true;
        } else {
            return drawRun(token);
        }

        return false;
    }

    private static int number(String token, int start) {
        return Integer.parseInt(token.substring(start, token.indexOf("]", start)));
    }

    private boolean drawRun(String token) {
        if (text.typewriterEnabled && MarkupText.remainingCharacters < token.length()) {
            String prefix = token.substring(0, MarkupText.remainingCharacters);
            drawWithShadow(prefix);

            // The original also measures the whole run here and discards the
            // width. The call is kept for fidelity.
            GameCanvas.font.getBBoxWidth(token);
            MarkupText.remainingCharacters -= prefix.length();
            text.drawnCharacters += prefix.length();
            return true;
        }

        drawWithShadow(token);
        if (appendWidth) {
            penX += GameCanvas.font.getBBoxWidth(token);
            appendWidth = false;
        } else {
            penX = GameCanvas.font.getBBoxWidth(token);
        }
        if (text.typewriterEnabled) {
            MarkupText.remainingCharacters -= token.length();
        }
        text.drawnCharacters += token.length();
        return false;
    }

    private void drawWithShadow(String run) {
        int alignment = MarkupText.alignment;
        int x = MarkupText.alignmentX[alignment] + penX;
        if (MarkupText.shadowEnabled) {
            graphics.setColor(MarkupText.shadowColor);
            MarkupText.drawAligned(graphics, run, x + 1, y + 1, alignment);
            graphics.setColor(MarkupText.textColor);
        }
        MarkupText.drawAligned(graphics, run, x, y, alignment);
    }
}
