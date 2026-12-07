package scene;

/**
 * Builds and checks the answer string of an {@link ArrangementAnswerScene}.
 *
 * The answer lists one field per slot in answer order, separated by commas.
 * A field is the value of the slot's piece or "x" for an empty slot. A slot
 * that any solution marks with "-" always gives "-". For example, values
 * 1, 4 and an empty slot give "1,4,x".
 */
final class ArrangementAnswerFormat {
    private ArrangementAnswerFormat() {
    }

    /**
     * Build the answer string.
     *
     * @param slotPieces piece index in each slot, or -1 for an empty slot
     * @param pieceValues number written for each piece
     * @param answerPositions position of each slot's field in the answer
     * @param solutions accepted answers, used to find ignored slots
     */
    static String describe(int[] slotPieces, int[] pieceValues, int[] answerPositions, String[] solutions) {
        String[] fields = new String[slotPieces.length];
        for (int slot = 0; slot < slotPieces.length; slot++) {
            boolean ignored = false;
            for (int solution = 0; solution < solutions.length; solution++) {
                if (solutionIgnoresSlot(solutions[solution], slot)) {
                    ignored = true;
                    break;
                }
            }

            String field;
            if (ignored) {
                field = "-";
            } else if (slotPieces[slot] == -1) {
                field = "x";
            } else {
                field = Integer.toString(pieceValues[slotPieces[slot]]);
            }

            fields[answerPositions[slot]] = field;
        }

        return String.join(",", fields);
    }

    static boolean matchesSolution(String answer, String[] solutions) {
        for (int solution = 0; solution < solutions.length; solution++) {
            if (answer.equals(solutions[solution])) {
                return true;
            }
        }

        return false;
    }

    /**
     * Return whether a solution has "-" as the field for a slot.
     *
     * Only the character before each comma is checked. The last field is
     * compared with its own index plus one instead of its own index. A "-"
     * in the last field therefore never matches a real slot.
     */
    static boolean solutionIgnoresSlot(String solution, int slot) {
        int field = 0;

        for (int index = 0; index < solution.length(); index++) {
            if (solution.charAt(index) == ',') {
                if (field == slot) {
                    return solution.charAt(index - 1) == '-';
                }

                field++;
            } else if (index == solution.length() - 1 && slot == field + 1) {
                return solution.charAt(index) == '-';
            }
        }

        return false;
    }
}
