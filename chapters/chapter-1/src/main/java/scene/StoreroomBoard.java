package scene;

import c.GameCanvas;
import data.SaveData;

/**
 * The storeroom's light puzzle grid and the map file that defines it.
 *
 * The grid has 9 rows and 11 columns of cell codes. The 4 by 5 part slots
 * are the cells with an odd row and an odd column. Breakable walls sit
 * between slots. The outer ring holds boundaries and the light source.
 */
final class StoreroomBoard {
    static final int CELL_EMPTY = 0;
    static final int CELL_LIGHT_SOURCE = 1;
    // The goal. The tutorial calls it 壊れた電灯, a broken electric light.
    static final int CELL_BULB = 2;
    // The map file names each mirror by the side that reflects light.
    static final int CELL_MIRROR_UPPER_LEFT = 3;
    static final int CELL_MIRROR_LOWER_RIGHT = 4;
    static final int CELL_MIRROR_LOWER_LEFT = 5;
    static final int CELL_MIRROR_UPPER_RIGHT = 6;
    static final int CELL_HOLE = 7;
    // A hole covered by a floorboard part. The map file calls it a lid.
    static final int CELL_FLOORBOARD = 8;
    // The map file calls code 9 ブロック (block).
    static final int CELL_WALL = 9;
    static final int CELL_SIDE_BOUNDARY = 10;
    static final int CELL_END_BOUNDARY = 11;

    /**
     * The map file text. The initial value is test data that the map file
     * replaces before use.
     *
     * Lines that start with a number sign are comments. The test data's
     * comments say roughly: "This is test data." "Items have rules. Always
     * use the numbers below." The legend then names the cell codes: 0 blank,
     * 1 light start point, 2 goal point, 3 mirror 1 (reflects upper left),
     * 4 mirror 2 (reflects lower right), 5 mirror 3 (reflects lower left),
     * 6 mirror 4 (reflects upper right), 7 hole, 8 lid and 9 block. Codes 10
     * and 11 are "for wall detection, so do not change them (except to move
     * the light start point)". The test data lacks a line break between the
     * entries for 9 and 10.
     *
     * The grid follows as 9 rows of 11 comma-separated cells. Then come the
     * comments "The light direction is set by a number" and "Which way the
     * light travels from its position (1)". They list 0 up, 1 right, 2 down
     * and 3 left. The "方向" (direction) entry sets that first direction.
     * The "文言" (text) entry holds the diary text. The test diary text is
     * placeholder hiragana. Its trailing comment says "Always end with a
     * line break". The parser keeps that comment as part of the diary text.
     */
    String mapText = "#これはテストデータです\n"
        + "#アイテムにはルールがあり必ず以下の数値にしてください。\n"
        + "#0:空白\n"
        + "#1:光の開始地点\n"
        + "#2:ゴール地点\n"
        + "#3:鏡1(左上反射)／\n"
        + "#4:鏡2(右下反射)／\n"
        + "#5:鏡3(左下反射)＼\n"
        + "#6:鏡4(右上反射)＼\n"
        + "#7:穴\n"
        + "#8:蓋\n"
        + "#9:ブロック#10,11: 壁判定用の為変更しないでください(光の開始地点変更除く)\n"
        + "#MAP\n"
        + "10,11,11,11,11, 1,11,11,11,11,10,\n"
        + "10, 0, 0, 0, 0, 0, 0, 0, 0, 0,10,\n"
        + "10, 0, 0, 0, 0, 9, 0, 0, 0, 0,10,\n"
        + "10, 0, 0, 0, 0, 0, 9, 2, 0, 0,10,\n"
        + "10, 0, 0, 0, 0, 0, 0, 0, 0, 0,10,\n"
        + "10, 0, 0, 0, 0, 0, 9, 0, 0, 0,10,\n"
        + "10, 0, 0, 0, 0, 9, 0, 9, 0, 0,10,\n"
        + "10, 0, 0, 0, 0, 0, 0, 7, 0, 0,10,\n"
        + "10,11,11,11,11,11,11,11,11,11,10,\n"
        + "\n"
        + "#光の方向は数値で決めます\n"
        + "#光の位置(1)からどの方向へ進むのか\n"
        + "#0:上方向へ\n"
        + "#1:右方向へ\n"
        + "#2:下方向へ\n"
        + "#3:左方向へ\n"
        + "方向 = 2 \n"
        + "文言 = あああああああああああああ[br]"
        + "あああああああああああああ[br]"
        + "あああああああああああああ[br]"
        + "あああああああああああああ[br]"
        + "あああああああああああああ[br]"
        + "あああああああああああああ[end]#必ず最後は改行\n";
    // The diary markup from the map file's "文言" entry.
    String diaryText;
    // The live grid, indexed as [row][column].
    int[][] cells;
    private int[][] layoutCells;

    /** Return whether a cell holds the given code. */
    boolean cellIs(int cell, int row, int column) {
        boolean matches = false;
        if (cells[row][column] == cell) {
            matches = true;
        }

        return matches;
    }

    /**
     * Return the wall's ordinal among walls in row-major order, or -1.
     *
     * The ordinal selects the wall sprite that StoreroomPieces placed.
     * The column comes first here, unlike in {@link #cellIs}.
     */
    int wallOrdinalAt(int column, int row) {
        int ordinal = 0;

        for (int scanRow = 0; scanRow < 9; scanRow++) {
            for (int scanColumn = 0; scanColumn < 11; scanColumn++) {
                if (cells[scanRow][scanColumn] == CELL_WALL) {
                    if (scanRow == row && scanColumn == column) {
                        return ordinal;
                    }

                    ordinal++;
                }
            }
        }

        return -1;
    }

    /**
     * Parse map text, then choose the initial layout or the saved cells.
     *
     * Every call replaces the parsed layout and reads the diary text. The
     * grid cells, light source and direction are parsed only when
     * {@code diaryOnly} is false. The parsed layout becomes the live grid
     * while the save's storeroom introduction is pending. Otherwise the
     * saved cells are copied into the existing grid. Malformed text throws.
     */
    void load(GameCanvas game, String text, boolean diaryOnly, StoreroomBeam beam) {
        layoutCells = new int[9][11];
        int valueStart = 0;
        int lineEnd = 0;
        int cellIndex = 0;
        StringBuffer remaining = new StringBuffer(text);

        while (!remaining.toString().trim().equals("")) {
            switch (remaining.toString().trim().charAt(0)) {
                case '#':
                    lineEnd = remaining.toString().indexOf("\n");
                    remaining.delete(0, lineEnd + 1);
                    break;
                case '文':
                    // "文言" (text) holds the diary text.
                    valueStart = remaining.toString().indexOf("=") + 1;
                    lineEnd = remaining.toString().indexOf("\n", valueStart);
                    diaryText = remaining.toString().substring(valueStart, lineEnd).trim();
                    remaining.delete(0, lineEnd + 1);
                    break;
                case '方':
                    // "方向" (direction) selects the light's first direction.
                    valueStart = remaining.toString().indexOf("=") + 1;
                    lineEnd = remaining.toString().indexOf("\n", valueStart);
                    if (!diaryOnly) {
                        String value = remaining.toString().substring(valueStart, lineEnd);
                        beam.startDirection = Integer.parseInt(value.trim());
                        beam.direction = beam.startDirection;
                    }

                    remaining.delete(0, lineEnd + 1);
                    break;
                default:
                    lineEnd = remaining.toString().indexOf(",");
                    String cellValue = remaining.toString().substring(0, lineEnd);
                    if (!diaryOnly) {
                        cellIndex = parseCell(cellValue, cellIndex, beam);
                    }

                    remaining.delete(0, lineEnd + 1);
            }
        }

        if (game.saveData.getStoreroom().getIntroPending() == 1) {
            useLayout(game.saveData);
        } else {
            for (int row = 0; row < 9; row++) {
                for (int column = 0; column < 11; column++) {
                    cells[row][column] = game.saveData.getStoreroom().getCell(row, column);
                }
            }
        }
    }

    /** Store one comma-separated layout cell and return the next index. */
    private int parseCell(String value, int cellIndex, StoreroomBeam beam) {
        layoutCells[cellIndex / 11][cellIndex % 11] = Integer.parseInt(value.trim());
        if (layoutCells[cellIndex / 11][cellIndex % 11] == CELL_LIGHT_SOURCE) {
            beam.startColumn = cellIndex % 11;
            beam.startRow = cellIndex / 11;
            beam.headColumn = beam.startColumn;
            beam.headRow = beam.startRow;
        }

        return cellIndex + 1;
    }

    /**
     * Make the last parsed layout the live grid and record its floorboards.
     *
     * The grid shares the layout array. Floorboard cells are added to the
     * save's list without clearing existing entries.
     */
    void useLayout(SaveData save) {
        cells = layoutCells;

        for (int slotRow = 0; slotRow < 4; slotRow++) {
            for (int slotColumn = 0; slotColumn < 5; slotColumn++) {
                if (cells[slotRow * 2 + 1][slotColumn * 2 + 1] == CELL_FLOORBOARD) {
                    int row = slotRow * 2 + 1;
                    int column = slotColumn * 2 + 1;
                    save.getStoreroom().addFloorboardCell(row * 11 + column);
                }
            }
        }
    }

    /** Copy the live grid into the save. */
    void saveCells(SaveData save) {
        for (int row = 0; row < 9; row++) {
            for (int column = 0; column < 11; column++) {
                save.getStoreroom().setCell(row, column, cells[row][column]);
            }
        }
    }
}
