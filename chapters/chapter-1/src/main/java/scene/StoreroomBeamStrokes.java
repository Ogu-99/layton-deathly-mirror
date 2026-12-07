package scene;

import c.DrawableNode;
import c.ImageSprite;
import c.RectangleNode;
import c.ResourceArchive;

/**
 * The rectangles that draw the storeroom's light beam.
 *
 * Each segment draws five strokes: a three-pixel core and four one-pixel
 * edges. Edge bands start at offsets 0, 36, 72 and 108 of the edge array.
 * The first two bands are bright and the last two are dim. Segment zero is
 * an undrawn anchor at the light source that the first segment extends.
 * Positions are pixels. Directions are 0 up, 1 right, 2 down and 3 left.
 */
final class StoreroomBeamStrokes {
    private static final int LAST_SEGMENT = 35;

    // Pixel extents added to a stopped segment, indexed by stop shape.
    // Shapes 0 to 3 are boundaries, 4 to 7 walls and 8 to 11 mirror backs.
    // Entry 12 is never used. Each entry is {x extent, y extent}.
    private final int[][] stopExtents = new int[][]{
        {25, 25}, {25, 18}, {25, 25}, {25, 18}, {18, 18}, {25, 18}, {25, 18}, {25, 19}, {18, 18}, {25, 18}, {15, 18},
        {25, 4}, {25, 18}
    };
    private final RectangleNode[] cores = new RectangleNode[36];
    private final RectangleNode[] edges = new RectangleNode[144];
    private ImageSprite sourceMarker;
    private int segment;
    private boolean innerEdgesVisible;
    private boolean outerEdgesVisible;
    private int innerFlickerFrame = 1;
    private int outerFlickerFrame = 4;

    /** Start at segment one and restore the flicker state. */
    void resetForVisit() {
        segment = 1;
        innerEdgesVisible = true;
        outerEdgesVisible = true;
        innerFlickerFrame = 1;
        outerFlickerFrame = 4;
    }

    /**
     * Stretch the current segment from the previous one to a head pixel.
     *
     * A stop shape of -1 means the head has not stopped. Other shapes add
     * that shape's extent so the segment reaches the obstacle.
     */
    void stretch(int stopShape, int direction, int headX, int headY) {
        for (int stroke = 0; stroke < 5; stroke++) {
            RectangleNode current = strokeAt(stroke, segment);
            RectangleNode previous = strokeAt(stroke, segment - 1);
            int thickness = stroke == 0 ? 3 : 1;
            if (stopShape != -1) {
                stretchToStop(current, previous, thickness, stopExtents[stopShape], direction, headX, headY);
            } else {
                stretchToHead(current, previous, thickness, direction, headX, headY);
            }
        }

        for (int stroke = 0; stroke < 5; stroke++) {
            strokeAt(stroke, segment).setVisible(true);
        }
    }

    private static void stretchToStop(
        RectangleNode current,
        RectangleNode previous,
        int thickness,
        int[] extent,
        int direction,
        int headX,
        int headY
    ) {
        int extentX = extent[0];
        int extentY = extent[1];
        switch (direction) {
            case 0:
                current.y = previous.y - (previous.y - headY + extentY) + 2;
                current.setSize(thickness, previous.y - headY + extentY);
                break;
            case 1:
                current.setSize(headX - previous.x + extentX, thickness);
                break;
            case 2:
                current.setSize(thickness, headY - previous.y + extentY);
                break;
            case 3:
                current.x = previous.x - (previous.x - headX + extentX) + 5;
                current.setSize(previous.x - headX + extentX, thickness);
        }
    }

    private static void stretchToHead(
        RectangleNode current,
        RectangleNode previous,
        int thickness,
        int direction,
        int headX,
        int headY
    ) {
        switch (direction) {
            case 0:
                current.y = previous.y - (previous.y - headY) + 3;
                current.setSize(thickness, previous.y - headY + 2);
                break;
            case 1:
                current.setSize(headX - previous.x, thickness);
                break;
            case 2:
                current.setSize(thickness, headY - previous.y);
                break;
            case 3:
                current.x = previous.x - (previous.x - headX) + 3;
                current.setSize(previous.x - headX + 2, thickness);
        }
    }

    /** Return the core for stroke zero or an edge for strokes 1 to 4. */
    private RectangleNode strokeAt(int stroke, int segmentIndex) {
        if (stroke == 0) {
            return cores[segmentIndex];
        }

        return edges[segmentIndex + (stroke - 1) * 36];
    }

    /** Start the next segment at a pixel. The last segment is reused. */
    void addSegment(int x, int y) {
        segment++;
        if (segment > LAST_SEGMENT) {
            segment = LAST_SEGMENT;
        }

        placeStrokes(segment, x, y);
    }

    private void placeStrokes(int segmentIndex, int x, int y) {
        cores[segmentIndex].setPosition(x, y);
        edges[segmentIndex].setPosition(x - 1, y - 1);
        edges[segmentIndex + 36].setPosition(x + 3, y + 3);
        edges[segmentIndex + 72].setPosition(x - 2, y - 2);
        edges[segmentIndex + 108].setPosition(x + 4, y + 4);
    }

    /**
     * Return to segment one, place it at a cell and hide every segment.
     *
     * Light that starts sideways or downward begins at a fixed x or y
     * inside the boundary instead of the cell position.
     */
    void restart(int column, int row, int startDirection) {
        segment = 1;

        for (int segmentIndex = 1; segmentIndex < 36; segmentIndex++) {
            if (segmentIndex == 1) {
                placeStrokes(segmentIndex, column * 19 + 25, row * 19 + 18);
                if (startDirection == 3) {
                    setStrokeX(segmentIndex, 220);
                } else if (startDirection == 1) {
                    setStrokeX(segmentIndex, 18);
                } else if (startDirection == 2) {
                    setStrokeY(segmentIndex, 13);
                }
            }

            for (int stroke = 0; stroke < 5; stroke++) {
                strokeAt(stroke, segmentIndex).setVisible(false);
            }
        }
    }

    private void setStrokeX(int segmentIndex, int x) {
        for (int stroke = 0; stroke < 5; stroke++) {
            strokeAt(stroke, segmentIndex).x = x;
        }
    }

    private void setStrokeY(int segmentIndex, int y) {
        for (int stroke = 0; stroke < 5; stroke++) {
            strokeAt(stroke, segmentIndex).y = y;
        }
    }

    /**
     * Show or hide the drawn segments' edges, then advance the flicker.
     *
     * Bright edges hide for one update in five. Dim edges show for only one
     * update in five.
     */
    void flickerEdges() {
        for (int segmentIndex = 1; segmentIndex < 36; segmentIndex++) {
            if (segmentIndex < segment + 1) {
                edges[segmentIndex + 72].setVisible(outerEdgesVisible);
                edges[segmentIndex + 108].setVisible(outerEdgesVisible);
                edges[segmentIndex].setVisible(innerEdgesVisible);
                edges[segmentIndex + 36].setVisible(innerEdgesVisible);
            }
        }

        outerFlickerFrame++;
        if (outerFlickerFrame > 4) {
            outerFlickerFrame = 0;
            outerEdgesVisible = true;
        } else {
            outerEdgesVisible = false;
        }

        innerFlickerFrame++;
        if (innerFlickerFrame > 3) {
            innerFlickerFrame = -1;
            innerEdgesVisible = false;
        } else {
            innerEdgesVisible = true;
        }
    }

    /**
     * Create the source marker, the anchor and the segment strokes.
     *
     * The cell must hold the light source. Drawn strokes are attached to
     * the background in segment order.
     */
    void build(DrawableNode background, ResourceArchive resources, int column, int row, int startDirection) {
        int sourceX = 25;
        int sourceY = 18;
        switch (startDirection) {
            case 0:
                sourceY = 28;
                break;
            case 1:
                sourceX = 18;
                break;
            case 2:
                sourceY = 13;
                break;
            case 3:
                sourceX = 35;
        }

        int[][] anchorSizes = new int[][]{{3, 86}, {7, 3}, {3, 18}, {25, 3}};
        sourceMarker = ImageSprite.create(resources.image("p_ana_small.gif"));
        background.addChildAt(
            sourceMarker,
            column * 19 + sourceX - sourceMarker.getWidth() / 2,
            row * 19 + sourceY - sourceMarker.getHeight() / 2 + 2
        );
        int anchorX = column * 19 + sourceX;
        int anchorY = row * 19 + sourceY;
        cores[0] = RectangleNode.create(1, 1, 1, 255, 255, 0, 128);
        cores[0].setBounds(anchorX, anchorY, anchorSizes[startDirection][0], anchorSizes[startDirection][1]);

        for (int band = 0; band < 4; band++) {
            edges[band * 36] = RectangleNode.create(1, 1, 1, 255, 255, 0, 128);
            edges[band * 36].setBounds(
                anchorX,
                anchorY,
                anchorSizes[startDirection][0],
                anchorSizes[startDirection][1]
            );
        }

        for (int segmentIndex = 1; segmentIndex < 36; segmentIndex++) {
            cores[segmentIndex] = RectangleNode.create(0, 0, 1, 255, 255, 0, 128);
            background.addChild(cores[segmentIndex]);
            edges[segmentIndex] = RectangleNode.create(0, 0, 1, 255, 255, 0, 128);
            edges[segmentIndex + 36] = RectangleNode.create(0, 0, 1, 255, 255, 0, 128);
            edges[segmentIndex + 72] = RectangleNode.create(0, 0, 1, 150, 150, 0, 128);
            edges[segmentIndex + 108] = RectangleNode.create(0, 0, 1, 150, 150, 0, 128);
            background.addChild(edges[segmentIndex]);
            background.addChild(edges[segmentIndex + 36]);
            background.addChild(edges[segmentIndex + 72]);
            background.addChild(edges[segmentIndex + 108]);
        }
    }

    /** Detach and drop the strokes. */
    void releaseStrokes() {
        for (int segmentIndex = 0; segmentIndex < 36; segmentIndex++) {
            if (cores[segmentIndex] != null) {
                cores[segmentIndex].detach();
                cores[segmentIndex] = null;
            }
        }

        for (int edge = 0; edge < 144; edge++) {
            if (edges[edge] != null) {
                edges[edge].detach();
                edges[edge] = null;
            }
        }
    }

    /** Detach and drop the light source marker. */
    void releaseSourceMarker() {
        if (sourceMarker != null) {
            sourceMarker.detach();
            sourceMarker = null;
        }
    }
}
