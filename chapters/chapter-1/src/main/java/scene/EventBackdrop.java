package scene;

import c.EventScript;
import c.GameCanvas;
import c.ImageSprite;
import c.RectangleNode;
import c.ResourceArchive;
import c.SceneGraph;

/**
 * Event background, its color mask and the resources named by LoadData.
 *
 * The background starts as the cursor image until SetBG selects a loaded
 * image. The mask is a full-screen rectangle drawn over the background.
 * The scene creates the nodes on entry. LoadData resources stay loaded
 * until the scene releases them on exit.
 */
final class EventBackdrop {
    private final ResourceArchive resources = new ResourceArchive();
    private String[] resourceNames;
    private ImageSprite background;
    private RectangleNode mask;

    void create(SceneGraph graph) {
        this.background = ImageSprite.create(GameCanvas.commonResources.image("i_cur.gif"));
        graph.addChildAt(this.background, 0, 0);
        this.mask = RectangleNode.create(240, 240, 1, 0, 0, 0, 0);
        graph.addChildAt(this.mask, 0, 0);
    }

    /** Return the background node. Choice labels are attached to it. */
    ImageSprite background() {
        return this.background;
    }

    /** Return the LoadData archive with bundles, images and sounds. */
    ResourceArchive resources() {
        return this.resources;
    }

    /** Load the LoadData list. Later SetBG indices refer to these names. */
    boolean load(String[] names) {
        this.resourceNames = names;
        return this.resources.load(this.resourceNames);
    }

    /** Show a loaded image by its LoadData index and clear the flip. */
    void show(int index) {
        this.background.setImage(this.resources.image(this.resourceNames[index]));
        this.background.setFlipMode(0);
    }

    void toggleFlip() {
        if (this.background.getFlipMode() == 0) {
            this.background.setFlipMode(1);
        } else {
            this.background.setFlipMode(0);
        }
    }

    void setMask(EventScript script) {
        this.mask.setColor(script.maskRed, script.maskGreen, script.maskBlue, script.maskAlpha);
    }

    /** Detach the mask and then the background. */
    void release(SceneGraph graph) {
        graph.removeChild(this.mask);
        this.mask = null;
        graph.removeChild(this.background);
        this.background = null;
    }

    void releaseResources() {
        this.resources.release();
    }
}
