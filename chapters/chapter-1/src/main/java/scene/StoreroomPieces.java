package scene;

import c.DrawableNode;
import c.GameCanvas;
import c.ImageSprite;
import c.ResourceArchive;
import com.nttdocomo.ui.Image;
import data.SaveData;

/**
 * Sprites for the pieces on the storeroom grid and for the held part.
 *
 * Mirror sprite arrays have one entry for each mirror on the grid or in
 * the part slots when the storeroom opens. Holes, floorboards and walls
 * have twenty sprites each. A piece in grid row r and column c is drawn at
 * pixel x {@code c * 19 + 9} and y {@code r * 19 + 1} plus a per-piece
 * offset.
 */
final class StoreroomPieces {
    private final StoreroomBoard board;
    private final StoreroomView view;
    private ImageSprite[] upperLeftMirrors;
    private ImageSprite[] lowerRightMirrors;
    private ImageSprite[] lowerLeftMirrors;
    private ImageSprite[] upperRightMirrors;
    private ImageSprite[] holes;
    private ImageSprite[] floorboards;
    // A hammer strike hides every wall. Then refresh shows the remaining ones.
    ImageSprite[] walls;

    StoreroomPieces(StoreroomBoard board, StoreroomView view) {
        this.board = board;
        this.view = view;
    }

    /** Size the sprite arrays from the grid and the unplaced part slots. */
    void allocate(int[] partSlots) {
        int upperLeftCount = 0;
        int lowerRightCount = 0;
        int lowerLeftCount = 0;
        int upperRightCount = 0;

        for (int row = 0; row < 9; row++) {
            for (int column = 0; column < 11; column++) {
                if (board.cellIs(StoreroomBoard.CELL_MIRROR_UPPER_LEFT, row, column)) {
                    upperLeftCount++;
                } else if (board.cellIs(StoreroomBoard.CELL_MIRROR_LOWER_RIGHT, row, column)) {
                    lowerRightCount++;
                } else if (board.cellIs(StoreroomBoard.CELL_MIRROR_LOWER_LEFT, row, column)) {
                    lowerLeftCount++;
                } else if (board.cellIs(StoreroomBoard.CELL_MIRROR_UPPER_RIGHT, row, column)) {
                    upperRightCount++;
                }
            }
        }

        for (int slot = 0; slot < partSlots.length; slot++) {
            if (partSlots[slot] == 1) {
                upperLeftCount++;
            }

            if (partSlots[slot] == 2) {
                lowerRightCount++;
            }

            if (partSlots[slot] == 3) {
                lowerLeftCount++;
            }

            if (partSlots[slot] == 4) {
                upperRightCount++;
            }
        }

        upperLeftMirrors = new ImageSprite[upperLeftCount];
        lowerRightMirrors = new ImageSprite[lowerRightCount];
        lowerLeftMirrors = new ImageSprite[lowerLeftCount];
        upperRightMirrors = new ImageSprite[upperRightCount];
        holes = new ImageSprite[20];
        floorboards = new ImageSprite[20];
        walls = new ImageSprite[20];
    }

    /** Create hidden holes, then floorboards at the save's recorded cells. */
    void buildHolesAndFloorboards(DrawableNode background, ResourceArchive resources, SaveData save) {
        for (int index = 0; index < holes.length; index++) {
            holes[index] = ImageSprite.create(resources.image("p_ana.gif"));
            holes[index].setVisible(false);
            background.addChild(holes[index]);
        }

        for (int index = 0; index < floorboards.length; index++) {
            floorboards[index] = ImageSprite.create(resources.image("p_yuka.gif"));
            floorboards[index].setVisible(false);
            background.addChild(floorboards[index]);
            int cellIndex = save.getStoreroom().getFloorboardCell(index);
            if (cellIndex != 0) {
                floorboards[index].setPosition(cellIndex % 11 * 19 + 9, cellIndex / 11 * 19 + 1);
                floorboards[index].setVisible(true);
            }
        }
    }

    /** Create hidden mirror sprites, flipped to face each mirror type. */
    void buildMirrors(DrawableNode background, ResourceArchive resources) {
        buildMirrorSprites(upperLeftMirrors, 1, background, resources);
        buildMirrorSprites(lowerRightMirrors, 5, background, resources);
        buildMirrorSprites(lowerLeftMirrors, 6, background, resources);

        for (int index = 0; index < upperRightMirrors.length; index++) {
            upperRightMirrors[index] = ImageSprite.create(resources.image("p_kagami.gif"));
            upperRightMirrors[index].setVisible(false);
            background.addChild(upperRightMirrors[index]);
        }
    }

    private static void buildMirrorSprites(
        ImageSprite[] sprites,
        int flipMode,
        DrawableNode background,
        ResourceArchive resources
    ) {
        for (int index = 0; index < sprites.length; index++) {
            ImageSprite sprite = ImageSprite.create(resources.image("p_kagami.gif"));
            sprites[index] = sprite;
            sprite.setFlipMode(flipMode);
            sprite.setVisible(false);
            background.addChild(sprite);
        }
    }

    /** Create wall sprites parked at x -10. Refresh places the used ones. */
    void buildWalls(DrawableNode background, ResourceArchive resources) {
        for (int index = 0; index < walls.length; index++) {
            walls[index] = ImageSprite.create(resources.image("p_kabe.gif"));
            background.addChildAt(walls[index], -10, 0);
        }
    }

    void hideFloorboards() {
        for (int index = 0; index < floorboards.length; index++) {
            floorboards[index].setVisible(false);
        }
    }

    /**
     * Place piece sprites from the grid and the save's floorboard cells.
     *
     * Mirrors are hidden first and shown again where the grid has them.
     * Holes, walls and floorboards are placed and shown but never hidden
     * here. The lamp moves to the bulb cell.
     */
    void refresh(GameCanvas game) {
        hideAll(upperLeftMirrors);
        hideAll(lowerRightMirrors);
        hideAll(lowerLeftMirrors);
        hideAll(upperRightMirrors);

        for (int index = 0; index < floorboards.length; index++) {
            int cellIndex = game.saveData.getStoreroom().getFloorboardCell(index);
            if (cellIndex != 0) {
                floorboards[index].setPosition(cellIndex % 11 * 19 + 9, cellIndex / 11 * 19 + 1);
                floorboards[index].setVisible(true);
            }
        }

        placeGridPieces();
    }

    private void placeGridPieces() {
        int upperLeftCount = 0;
        int lowerRightCount = 0;
        int lowerLeftCount = 0;
        int upperRightCount = 0;
        int holeCount = 0;
        int wallCount = 0;

        for (int row = 0; row < 9; row++) {
            for (int column = 0; column < 11; column++) {
                int x = column * 19 + 9;
                int y = row * 19 + 1;
                if (board.cellIs(StoreroomBoard.CELL_MIRROR_UPPER_LEFT, row, column)) {
                    show(upperLeftMirrors[upperLeftCount], x + 5, y + 5);
                    upperLeftCount++;
                } else if (board.cellIs(StoreroomBoard.CELL_MIRROR_LOWER_RIGHT, row, column)) {
                    show(lowerRightMirrors[lowerRightCount], x, y);
                    lowerRightCount++;
                } else if (board.cellIs(StoreroomBoard.CELL_MIRROR_LOWER_LEFT, row, column)) {
                    show(lowerLeftMirrors[lowerLeftCount], x + 4, y);
                    lowerLeftCount++;
                } else if (board.cellIs(StoreroomBoard.CELL_MIRROR_UPPER_RIGHT, row, column)) {
                    show(upperRightMirrors[upperRightCount], x - 1, y + 5);
                    upperRightCount++;
                } else if (board.cellIs(StoreroomBoard.CELL_HOLE, row, column)) {
                    show(holes[holeCount], x, y);
                    holeCount++;
                } else if (board.cellIs(StoreroomBoard.CELL_BULB, row, column)) {
                    view.lamp.setPosition(x, y + 6);
                } else if (board.cellIs(StoreroomBoard.CELL_WALL, row, column)) {
                    placeWall(walls[wallCount], column, x, y);
                    wallCount++;
                }
            }
        }
    }

    /** Walls in odd columns lie horizontally. Others are vertical. */
    private static void placeWall(ImageSprite wall, int column, int x, int y) {
        if (column % 2 == 1) {
            wall.setFlipMode(5);
            wall.setPosition(x, y + 14);
        } else {
            wall.setFlipMode(0);
            wall.setPosition(x + 14, y);
        }

        wall.setVisible(true);
    }

    private static void show(DrawableNode sprite, int x, int y) {
        sprite.setPosition(x, y);
        sprite.setVisible(true);
    }

    private static void hideAll(ImageSprite[] sprites) {
        for (int index = 0; index < sprites.length; index++) {
            sprites[index].setVisible(false);
        }
    }

    /**
     * Use part 1 to 4 for a mirror image or part 5 for a floorboard.
     *
     * Part 6 indexes past the image array and throws. A held floorboard
     * would arrive as 6 (cell code 8 minus 2). No reachable path passes it.
     */
    void setHeldPartImage(ResourceArchive resources, int partId) {
        Image[] images = new Image[]{
            null,
            resources.image("p_kagami.gif"),
            resources.image("p_kagami.gif"),
            resources.image("p_kagami.gif"),
            resources.image("p_kagami.gif"),
            resources.image("p_yuka.gif")
        };
        int[] flipModes = new int[]{0, 1, 5, 6, 0, 0};
        view.heldPart.setImage(images[partId]);
        view.heldPart.setFlipMode(flipModes[partId]);
    }

    /**
     * Show the held part over a slot, offset to match its placed sprite.
     *
     * Mirror parts 1 to 4 get their own offsets. Higher IDs get none.
     */
    void showHeldPart(int partId, int slotColumn, int slotRow) {
        int x = (slotColumn * 2 + 1) * 19 + 9;
        int y = (slotRow * 2 + 1) * 19 - 3;
        int[][] offsets = new int[][]{{0, 0}, {3, 0}, {3, -3}, {3, -3}, {3, 0}};
        if (partId < 5) {
            view.heldPart.setPosition(x + offsets[partId][0], y + offsets[partId][1]);
        } else {
            view.heldPart.setPosition(x, y);
        }

        view.heldPart.setVisible(true);
    }

    /**
     * Detach and drop the sprites. The original release order interleaves
     * walls, floorboards and holes.
     */
    void release() {
        for (int index = 0; index < 20; index++) {
            if (walls[index] != null) {
                walls[index].detach();
                walls[index] = null;
            }

            if (floorboards[index] != null) {
                floorboards[index].detach();
                floorboards[index] = null;
            }

            if (holes[index] != null) {
                holes[index].detach();
                holes[index] = null;
            }
        }

        releaseAll(upperRightMirrors);
        releaseAll(lowerLeftMirrors);
        releaseAll(lowerRightMirrors);
        releaseAll(upperLeftMirrors);
    }

    private static void releaseAll(ImageSprite[] sprites) {
        for (int index = 0; index < sprites.length; index++) {
            if (sprites[index] != null) {
                sprites[index].detach();
                sprites[index] = null;
            }
        }
    }
}
