package c;

import com.nttdocomo.ui.Graphics;

/** Parses the cmd, scd, rgb and sdw tags of markup text. */
final class MarkupCommands {
    /**
     * Handle a {@code [cmd=id,count,arg,...]} token.
     *
     * Return true to stop drawing at this token. That happens while the
     * command is pending and when it first becomes pending. Return false to
     * continue. A command whose id was already handled on this page is
     * skipped. The id -1 marks no command and is always skipped. The count
     * must be at least 1. A malformed token draws an error and returns
     * false. Fields set before the failure keep their new values.
     */
    static boolean command(MarkupText text, Graphics graphics, String token, int index) {
        int separator = token.indexOf(",", 5);
        try {
            int id = Integer.parseInt(token.substring(5, separator));
            if (text.getPendingCommand() != null && text.pendingCommandId == id) {
                return true;
            }
            for (int completed : text.completedCommands) {
                if (id == completed) {
                    id = -1;
                    break;
                }
            }
            if (id == -1) {
                return false;
            }

            text.commandCharacterOffset = text.drawnCharacters;
            text.pendingCommandId = id;
            int start = separator + 1;
            separator = token.indexOf(",", start);
            int count = Integer.parseInt(token.substring(start, separator));
            text.pendingCommand = new String[count];
            int argument;
            for (argument = 0; argument < count - 1; argument++) {
                start = separator + 1;
                separator = token.indexOf(",", start);
                text.pendingCommand[argument] = token.substring(start, separator);
            }
            start = separator + 1;
            separator = token.indexOf("]", start);
            text.pendingCommand[argument] = token.substring(start, separator);
            text.completedCommands.add(text.pendingCommandId);
            return true;
        } catch (Exception failure) {
            drawError(graphics, token, index);
            return false;
        }
    }

    /**
     * Handle a sound token such as {@code [scd=id,4,sound,play,channel,name]}.
     * The stop form is {@code [scd=id,3,sound,stop,channel]}.
     *
     * Each id runs once per page. The play form looks up the sound name in
     * the common resources. Other argument words are ignored but the id is
     * still recorded. Every argument except the last is echoed to standard
     * output.
     *
     * Return true while any command is pending, even for an id already
     * handled. Also return true on the draw that handles a new id. Return
     * false to continue. A malformed token draws an error and returns false.
     */
    static boolean sound(MarkupText text, Graphics graphics, String token, int index) {
        int separator = token.indexOf(",", 5);
        try {
            int id = Integer.parseInt(token.substring(5, separator));
            if (text.getPendingCommand() != null) {
                return true;
            }
            for (int completed : text.completedSoundCommands) {
                if (id == completed) {
                    id = -1;
                    break;
                }
            }
            if (id == -1) {
                return false;
            }

            text.commandCharacterOffset = text.drawnCharacters;
            int start = separator + 1;
            separator = token.indexOf(",", start);
            int count = Integer.parseInt(token.substring(start, separator));
            String[] arguments = new String[count];
            int argument;
            for (argument = 0; argument < count - 1; argument++) {
                start = separator + 1;
                separator = token.indexOf(",", start);
                arguments[argument] = token.substring(start, separator);
                System.out.print(" " + arguments[argument]);
            }
            start = separator + 1;
            separator = token.indexOf("]", start);
            arguments[argument] = token.substring(start, separator);
            if (arguments[0].equals("sound")) {
                if (arguments[1].equals("play")) {
                    int channel = Integer.parseInt(arguments[2]);
                    AudioPlayer.play(channel, GameCanvas.commonResources.sound(arguments[3]), 100);
                } else if (arguments[1].equals("stop")) {
                    AudioPlayer.stop(Integer.parseInt(arguments[2]));
                }
            }
            text.completedSoundCommands.add(id);
            return true;
        } catch (Exception failure) {
            drawError(graphics, token, index);
            return false;
        }
    }

    /**
     * Parse the red, green and blue values of an {@code [rgb=r,g,b]} or
     * {@code [sdw=r,g,b]} token.
     *
     * A malformed token draws an error. The result then holds the values
     * parsed before the failure and zero for the rest.
     */
    static int color(Graphics graphics, String token, int index) {
        int separator = token.indexOf(",", 5);
        int red = 0;
        int green = 0;
        int blue = 0;
        try {
            red = Integer.parseInt(token.substring(5, separator));
            int start = separator + 1;
            separator = token.indexOf(",", start);
            green = Integer.parseInt(token.substring(start, separator));
            start = separator + 1;
            separator = token.indexOf("]", start);
            blue = Integer.parseInt(token.substring(start, separator));
        } catch (Exception failure) {
            // Components parsed before the failure are kept.
            drawError(graphics, token, index);
        }

        return Graphics.getColorOfRGB(red, green, blue);
    }

    // Draw a red debug line at the top left. The graphics color stays red.
    private static void drawError(Graphics graphics, String token, int index) {
        graphics.setColor(Graphics.getColorOfRGB(255, 0, 0));
        String message = "ER[rgb=r,g,b] p=" + MarkupText.pageIndex + " i_s=" + index + " " + token;
        MarkupText.drawAligned(graphics, message, 10, 20, 0);
    }
}
