package scene;

import c.SceneGraph;
import nazo.PuzzleItemGroup;
import nazo.PuzzleArchive;

/**
 * Puzzle archive objects that follow the answer definition.
 *
 * They are shown with the puzzle menu and the answer controls. The answer
 * phase also moves their selection. When the first object is an animation
 * group, it is the pre-answer animation instead. That animation plays once
 * before the first answer. The reset, show and update methods skip it.
 */
final class PuzzleObjects {
    /** All objects after the answer definition, including the animation. */
    PuzzleItemGroup[] objects;
    /**
     * One when {@code objects[0]} is an animation group, otherwise zero.
     * It stays one after the animation has played.
     */
    int firstNonAnimationIndex;
    /** Animation still to play before the first answer, or null. */
    PuzzleItemGroup preAnswerAnimation;

    /** Collect the archive objects after the consumed answer definition. */
    void collect(PuzzleArchive puzzleArchive, int consumed) {
        int objectCount = puzzleArchive.objectCount;
        objects = new PuzzleItemGroup[objectCount - consumed];
        firstNonAnimationIndex = 0;
        for (int index = consumed; index < objectCount; index++) {
            objects[index - consumed] = (PuzzleItemGroup)puzzleArchive.objects[index];
        }

        // Kind 2 is PuzzleItemGroup.KIND_ANIMATION.
        if (consumed < objectCount && objects[0].kind == 2) {
            firstNonAnimationIndex = 1;
            if (PuzzleProgress.mistakeCount == 0 && PuzzleProgress.preAnswerAnimationShown == 0) {
                preAnswerAnimation = objects[0];
            }
        }
    }

    /** Attach the pre-answer animation if present. Then attach the rest. */
    void attach(SceneGraph graph) {
        if (preAnswerAnimation != null) {
            preAnswerAnimation.attach(graph, PuzzleScene.puzzleLeft, PuzzleScene.puzzleTop);
        }

        for (int index = firstNonAnimationIndex; index < objects.length; index++) {
            objects[index].attach(graph, PuzzleScene.puzzleLeft, PuzzleScene.puzzleTop);
        }
    }

    /** Rewind and hide every object except the pre-answer animation. */
    void reset() {
        for (int index = firstNonAnimationIndex; index < objects.length; index++) {
            objects[index].reset();
        }
    }

    void show() {
        for (int index = firstNonAnimationIndex; index < objects.length; index++) {
            objects[index].show();
        }
    }

    /** Rewind the same objects as reset and show them in front. */
    void resetAndShow() {
        for (int index = firstNonAnimationIndex; index < objects.length; index++) {
            objects[index].reset();
            objects[index].show();
        }
    }

    /** Rewind and hide the same objects as reset. Reset already hides them. */
    void resetAndHide() {
        for (int index = firstNonAnimationIndex; index < objects.length; index++) {
            objects[index].reset();
            objects[index].hide();
        }
    }

    void update() {
        for (int index = firstNonAnimationIndex; index < objects.length; index++) {
            objects[index].update();
        }
    }

    /** Release every object, including the animation. */
    void release() {
        preAnswerAnimation = null;
        if (objects == null) {
            return;
        }

        for (int index = 0; index < objects.length; index++) {
            if (objects[index] != null) {
                objects[index].release();
                objects[index] = null;
            }
        }

        objects = null;
    }
}
