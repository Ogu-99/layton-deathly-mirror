package c;

import com.nttdocomo.ui.Image;

/** Shared images and source rectangles for a sprite bundle. */
public final class SpriteParts {
    private Image[] images;
    private int[][] regions;

    private SpriteParts() {
    }

    /**
     * Keep shared references to images and part rectangles.
     *
     * Each row is [image index, source x, source y, width, height]. Coordinates
     * are pixels. No arrays are copied.
     */
    public static SpriteParts create(Image[] images, int[][] regions) {
        SpriteParts parts = new SpriteParts();
        parts.images = images;
        parts.regions = regions;

        return parts;
    }

    /** Dispose every shared image and null its slot in the shared array. */
    public final void dispose() {
        if (this.images != null) {
            for (int index = 0; index < this.images.length; index++) {
                if (this.images[index] != null) {
                    this.images[index].dispose();
                    this.images[index] = null;
                }
            }
        }

        this.images = null;
        this.regions = null;
    }

    /** Return the shared image that contains the requested part. */
    public final Image getImage(int partIndex) {
        return this.images[this.regions[partIndex][0]];
    }

    /** Read a region column: 0 image index, 1 x, 2 y, 3 width, 4 height. */
    public final int getRegionValue(int partIndex, int column) {
        return this.regions[partIndex][column];
    }
}
