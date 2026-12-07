package scene;

/**
 * Segment names and segment lists for {@link LineAnswerScene}.
 *
 * A segment name joins its two point indices with the lower index first.
 * For example, points 8 and 3 give "3,8". Drawn lists keep the newest
 * segment first.
 */
final class LineSegments {
    private LineSegments() {
    }

    /** Join two point indices. The caller puts the lower index first. */
    static String name(int firstPoint, int secondPoint) {
        return firstPoint + "," + secondPoint;
    }

    static boolean contains(String[] segments, String segment) {
        for (int index = 0; index < segments.length; index++) {
            if (segment.equals(segments[index])) {
                return true;
            }
        }

        return false;
    }

    /**
     * Return whether the drawn list has the solution's length and every
     * solution segment appears in it.
     *
     * The check counts matches over all pairs. A segment repeated in the
     * solution counts once per copy and can stand in for a missing one.
     */
    static boolean matchesSolution(String[] drawnSegments, String[] solutionSegments) {
        if (drawnSegments.length != solutionSegments.length) {
            return false;
        }

        int matches = 0;
        for (int solution = 0; solution < solutionSegments.length; solution++) {
            for (int drawn = 0; drawn < drawnSegments.length; drawn++) {
                if (solutionSegments[solution].equals(drawnSegments[drawn])) {
                    matches++;
                }
            }
        }

        return matches == solutionSegments.length;
    }

    static String[] prepend(String[] segments, String segment) {
        String[] result = new String[segments.length + 1];
        result[0] = segment;
        System.arraycopy(segments, 0, result, 1, segments.length);
        return result;
    }

    static String[] removeAt(String[] segments, int index) {
        String[] result = new String[segments.length - 1];
        System.arraycopy(segments, 0, result, 0, index);
        System.arraycopy(segments, index + 1, result, index, result.length - index);
        return result;
    }
}
