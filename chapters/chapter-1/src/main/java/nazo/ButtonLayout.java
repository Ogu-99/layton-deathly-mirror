package nazo;

/**
 * Cursor placement, menu position and result of one button.
 *
 * @param cursorFlipMode flip mode of the cursor sprite
 * @param cursorX cursor x relative to the button item
 * @param cursorY cursor y relative to the button item
 * @param column menu column for direction keys and number-key shortcuts
 * @param row menu row for direction keys and number-key shortcuts
 * @param result text returned when the button is chosen, such as "true"
 */
record ButtonLayout(int cursorFlipMode, int cursorX, int cursorY, int column, int row, String result) {
}
