package c;

import com.nttdocomo.ui.Graphics;

/**
 * Base class for objects positioned and drawn on the game canvas.
 *
 * Nodes form a tree. A node draws before its children. Siblings draw in
 * list order, so later siblings appear in front of earlier ones.
 */
public abstract class DrawableNode {
    protected DrawableNode parent = null;
    protected DrawableNode firstChild = null;
    private DrawableNode nextSibling = null;
    protected boolean visible;
    /** Horizontal position in the parent's pixel coordinates. */
    public int x = 0;
    /** Vertical position in the parent's pixel coordinates. */
    public int y = 0;
    private int moveStartX;
    private int moveStartY;
    private int moveTargetX;
    private int moveTargetY;
    private int moveFrames;
    private int moveFrame;
    /** Opacity from 0 to 255. Each subclass decides how it applies this. */
    public int alpha;
    /** 0 idle, 1 fading out, 2 out complete, 3 fading in, 4 in complete. */
    public int fadeState;
    /** Fade updates counted so far. */
    public int fadeFrame;
    /** Fade updates in the whole fade. */
    public int fadeFrames;

    public DrawableNode() {
        this.visible = true;
    }

    public final boolean isVisible() {
        return this.visible;
    }

    public final void setVisible(boolean visible) {
        this.visible = visible;
    }

    public abstract int getWidth();

    public abstract int getHeight();

    public final void setPosition(int x, int y) {
        this.x = x;
        this.y = y;
    }

    /**
     * Add a child after the existing children. Detach it from its old parent.
     *
     * The new child is last in draw order, so it appears in front.
     * The caller must keep the tree acyclic. This method does not check cycles.
     * The result is always true.
     */
    public final boolean addChild(DrawableNode child) {
        if (child.parent != null) {
            child.detach();
        }

        if (this.firstChild == null) {
            this.firstChild = child;
        } else {
            DrawableNode lastChild = this.firstChild;

            while (lastChild.nextSibling != null) {
                lastChild = lastChild.nextSibling;
            }

            lastChild.nextSibling = child;
        }

        child.parent = this;
        child.nextSibling = null;
        return true;
    }

    /** Add a child as {@link #addChild} does, then set its position. */
    public final boolean addChildAt(DrawableNode child, int x, int y) {
        boolean added = addChild(child);
        if (added) {
            child.setPosition(x, y);
        }

        return added;
    }

    /**
     * Detach a direct child without changing its descendants or coordinates.
     *
     * Return false if the node is not a direct child.
     */
    public final boolean removeChild(DrawableNode child) {
        DrawableNode previous = null;
        DrawableNode cursor = firstChild;
        while (cursor != null && cursor != child) {
            previous = cursor;
            cursor = cursor.nextSibling;
        }

        if (cursor == null) {
            return false;
        }

        if (previous == null) {
            firstChild = child.nextSibling;
        } else {
            previous.nextSibling = child.nextSibling;
        }

        child.parent = null;
        child.nextSibling = null;
        return true;
    }

    /** Remove this node from its parent. Return false if it has none. */
    public final boolean detach() {
        return this.parent != null && this.parent.removeChild(this);
    }

    /**
     * Move a direct child within the draw order.
     *
     * Zero is frontmost and one is second from the front. Minus one is
     * backmost and minus two is second from the back. Ranks beyond either
     * end clamp to that end. Return false if the node is not a direct child
     * or if it is the only child.
     */
    public final boolean setChildDrawOrder(DrawableNode child, int order) {
        boolean found = false;
        int otherCount = 0;
        DrawableNode previous = null;
        DrawableNode beforeChild = null;
        for (DrawableNode cursor = firstChild; cursor != null; cursor = cursor.nextSibling) {
            if (cursor == child) {
                found = true;
                beforeChild = previous;
            } else {
                otherCount++;
            }
            previous = cursor;
        }

        if (!found || otherCount == 0) {
            return false;
        }

        if (beforeChild == null) {
            firstChild = child.nextSibling;
        } else {
            beforeChild.nextSibling = child.nextSibling;
        }
        child.nextSibling = null;

        // Nonnegative ranks count from the front. Negative ranks count back.
        int index = order < 0 ? Math.min(-1 - order, otherCount) : Math.max(otherCount - order, 0);
        if (index == 0) {
            child.nextSibling = firstChild;
            firstChild = child;
        } else {
            DrawableNode insertAfter = firstChild;
            for (int step = 1; step < index; step++) {
                insertAfter = insertAfter.nextSibling;
            }

            child.nextSibling = insertAfter.nextSibling;
            insertAfter.nextSibling = child;
        }

        return true;
    }

    /**
     * Detach all descendants recursively. Their images stay loaded.
     */
    public final void clearChildren() {
        DrawableNode child = this.firstChild;

        while (child != null) {
            DrawableNode next = child.nextSibling;
            child.clearChildren();
            child.parent = null;
            child.nextSibling = null;
            child = next;
        }

        this.firstChild = null;
    }

    /**
     * Draw this subtree with accumulated parent offsets, then update fades.
     *
     * A visible node draws itself and then renders each child subtree.
     * Every node then updates its own fade and the fade of each direct
     * child. A hidden node still does both updates.
     */
    public final void renderTree(Graphics graphics, int parentX, int parentY) {
        if (this.visible) {
            this.draw(graphics, parentX, parentY);

            for (DrawableNode child = this.firstChild; child != null; child = child.nextSibling) {
                child.renderTree(graphics, parentX + this.x, parentY + this.y);
            }
        }

        this.updateFade(graphics);

        // A rendered child already updated its fade during its own traversal.
        // The parent updates it again. A hidden parent still updates each
        // child, but those children are not drawn.
        for (DrawableNode fadingChild = this.firstChild; fadingChild != null; fadingChild = fadingChild.nextSibling) {
            fadingChild.updateFade(graphics);
        }
    }

    /** Draw this node at its own position plus the parent offsets in pixels. */
    protected abstract void draw(Graphics graphics, int parentX, int parentY);

    /**
     * Advance this node's fade state. Traversal may call this twice per frame.
     *
     * Each subclass applies the fade differently. Some change alpha and
     * others only change visibility.
     */
    protected abstract void updateFade(Graphics graphics);

    /**
     * Capture the current position and target for integer interpolation.
     *
     * Movement advances only when {@link #advanceMove} is called. A frame
     * count of zero or less finishes at once without moving the node.
     */
    public final void startMove(int targetX, int targetY, int frames) {
        this.moveStartX = this.x;
        this.moveStartY = this.y;
        this.moveTargetX = targetX;
        this.moveTargetY = targetY;
        this.moveFrame = 0;
        this.moveFrames = frames;
    }

    /**
     * Advance one movement step and report whether movement was already done.
     *
     * The last scheduled step returns false. The next call returns true.
     */
    public final boolean advanceMove() {
        if (this.moveFrame >= this.moveFrames) {
            return true;
        }

        this.moveFrame++;

        // Keep int arithmetic. Widening would change overflow and rounding.
        int remaining = this.moveFrames - this.moveFrame;
        this.x = (this.moveStartX * remaining + this.moveTargetX * this.moveFrame) / this.moveFrames;
        this.y = (this.moveStartY * remaining + this.moveTargetY * this.moveFrame) / this.moveFrames;

        return false;
    }

    /** Store the opacity. Some subclasses also apply it to shared images. */
    public void setAlpha(int alpha) {
        this.alpha = alpha;
    }

    /**
     * Start a ten-update fade. Zero selects fade-out and other values fade-in.
     */
    public final void startFade(int direction) {
        this.startTimedFade(direction, 10);
    }

    /**
     * Start a fade on this node. Durations below one use ten updates.
     *
     * Zero selects fade-out and other values fade-in. Concrete nodes decide
     * how alpha, visibility and completion states change.
     */
    public final void startTimedFade(int direction, int frames) {
        if (frames < 1) {
            frames = 10;
        }

        if (direction == 0) {
            this.fadeState = 1;
        } else {
            this.fadeState = 3;
        }

        this.fadeFrame = 0;
        this.fadeFrames = frames;
    }

    /** Start a ten-update fade on this node and its direct children. */
    public final void startFadeWithChildren(int direction) {
        this.startTimedFadeWithChildren(direction, 10);
    }

    /**
     * Start a fade on this node and copy its state to direct children.
     *
     * Zero selects fade-out and other values fade-in. Durations below one
     * use one update. Grandchildren are not included.
     */
    public final void startTimedFadeWithChildren(int direction, int frames) {
        if (frames < 1) {
            frames = 1;
        }

        if (direction == 0) {
            this.fadeState = 1;
        } else {
            this.fadeState = 3;
        }

        this.fadeFrame = 0;
        this.fadeFrames = frames;
        this.setChildFadeState(this.fadeState, this.fadeFrame, this.fadeFrames);
    }

    /**
     * Copy fade state and counters to direct children. Leave this node alone.
     */
    public final void setChildFadeState(int state, int frame, int frames) {
        for (DrawableNode child = this.firstChild; child != null; child = child.nextSibling) {
            child.fadeState = state;
            child.fadeFrame = frame;
            child.fadeFrames = frames;
        }
    }
}
