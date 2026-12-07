package c;

/** Number formatting and delimited tables used by chapter resources. */
public final class GameStrings {
    /**
     * Prefix six zeros and return the last {@code width} characters.
     *
     * A width below the text length drops the leading characters.
     * A width over the padded length throws an index exception.
     * A minus sign is padded like a digit. The value -5 with width 6
     * gives "0000-5".
     */
    public static String zeroPad(int value, int width) {
        return padNumber(value, width, true);
    }

    private static String padNumber(int value, int width, boolean zeroFill) {
        String padded = (zeroFill ? "000000" : "      ") + value;
        return padded.substring(padded.length() - width);
    }

    // Counts occurrences that may overlap. The split loop consumes each
    // separator whole, so overlaps leave unused slots in the result.
    private static int countOverlapping(String text, String separator) {
        int position = 0;
        int count = 0;
        do {
            position = text.indexOf(separator, position);
            if (position != -1) {
                count++;
                position++;
            }
        } while (position != -1);

        return count;
    }

    /**
     * Split separator-terminated records and discard the unfinished tail.
     *
     * Map tables use CRLF separators. At least one separator must occur.
     * Without one the call throws an array-bounds exception. The call never
     * returns for an empty separator. Overlapping separators can leave null
     * slots.
     */
    public static String[] splitTerminated(String text, String separator) {
        return split(0, text, separator);
    }

    /**
     * Split all fields, including the final field after the last separator.
     *
     * A trailing separator produces an empty final field. Text with no
     * separator gives one field. The call never returns for an empty
     * separator. Overlapping separators can leave null slots.
     */
    public static String[] splitAll(String text, String separator) {
        return split(1, text, separator);
    }

    private static String[] split(int includeTail, String text, String separator) {
        int occurrences = countOverlapping(text, separator);
        String[] fields = new String[occurrences + (includeTail == 0 ? 0 : 1)];
        if (occurrences == 0) {
            fields[0] = text;
            return fields;
        }

        int field = 0;
        String remaining = text;
        int separatorAt;
        while ((separatorAt = remaining.indexOf(separator)) != -1) {
            fields[field] = remaining.substring(0, separatorAt);
            field++;
            remaining = remaining.substring(separatorAt + separator.length(), remaining.length());
        }

        if (includeTail == 1) {
            fields[fields.length - 1] = remaining;
        }

        return fields;
    }

    /**
     * Convert ASCII digits to full-width Shift-JIS digit bytes.
     *
     * Both byte conversions use the default charset, as the original does.
     * The game runs with Windows-31J. Text with any non-digit byte returns
     * {@code "error"}.
     */
    public static String toFullWidthDigits(String digits) {
        byte[] bytes = digits.getBytes();
        for (byte value : bytes) {
            if (value < 48 || value > 57) {
                return "error";
            }
        }

        byte[] fullWidth = new byte[bytes.length * 2];
        for (int index = 0; index < bytes.length; index++) {
            // Shift-JIS digits occupy 0x824F through 0x8258.
            fullWidth[index * 2] = (byte)0x82;
            fullWidth[index * 2 + 1] = (byte)(bytes[index] + 31);
        }

        return new String(fullWidth);
    }
}
