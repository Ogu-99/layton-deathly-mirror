package scene;

import c.AudioPlayer;
import c.BitmapNumber;
import c.DrawableNode;
import c.GameCanvas;
import c.GameScene;
import c.GameStrings;
import c.ImageSprite;
import c.ResourceArchive;
import c.SceneGraph;
import c.TextLabel;
import com.nttdocomo.ui.Graphics;

/**
 * The mansion map with the current room, objective and solved-puzzle count.
 *
 * The scene owns its own resource archive. Confirm or the 2 key returns to
 * {@link RoomScene}.
 */
public final class MapScene implements GameScene {
    private static final int SELECT_KEY = 1 << 20;
    // The 2 key is labeled as the back button in i_back.gif.
    private static final int BACK_KEY = 1 << 2;

    private static final int STATE_ENTERING = 0;
    private static final int STATE_SHOWING = 1;
    private static final int STATE_LEAVING = 99;

    // Slots in mapSprites. The map is attached to the scene. The others are
    // its children.
    private static final int MAP = 0;
    private static final int LOCATION_ICON = 1;
    private static final int SOLVED_LABEL = 2;
    private static final int LOCATION_BANNER = 3;
    private static final int OBJECTIVE_BANNER = 4;

    // Slots in bannerLabels.
    private static final int OBJECTIVE_TEXT = 0;
    private static final int LOCATION_TEXT = 1;

    private static final MapScene INSTANCE = new MapScene();

    private int state;
    // A zero-based row of map.dat. Room IDs start at one.
    private int locationRow;
    private DrawableNode[] mapSprites = new DrawableNode[5];
    private TextLabel[] bannerLabels = new TextLabel[2];
    private DrawableNode solvedCount;
    // The back label followed by its highlight.
    private DrawableNode[] backButton = new DrawableNode[2];
    private DrawableNode backCursor;
    private int backCursorFrame = 0;
    private int backCursorX;
    private int backCursorY;
    private ResourceArchive resources;
    private String objectiveText;
    private String locationName;
    // The [x, y] position of the location icon on the map.
    private int[] iconPosition = new int[2];
    // A zero-based index into the resource names. Zero is map_01.jpg.
    private int mapImageIndex;

    private MapScene() {
    }

    public static MapScene getInstance() {
        return INSTANCE;
    }

    /** Load the map resources and build the map. Failure leaves at once. */
    @Override
    public final void enter(GameCanvas canvas) {
        SceneGraph sceneGraph = canvas.sceneGraph;
        resources = new ResourceArchive();
        canvas.setBackground(Graphics.getColorOfRGB(0, 0, 0));
        state = STATE_ENTERING;
        String[] resourceNames = new String[]{
            "map_01.jpg",
            "font7.gif",
            "i_mapico.gif",
            "i_toketa.gif",
            "map_basyo.gif",
            "map_mokuteki.gif",
            "map.dat",
            "target.dat"
        };
        if (!resources.load(resourceNames)) {
            state = STATE_LEAVING;
            return;
        }

        state = STATE_ENTERING;
        bannerLabels[OBJECTIVE_TEXT] = TextLabel.create("");
        bannerLabels[LOCATION_TEXT] = TextLabel.create("");
        locationRow = canvas.saveData.getRoomId() - 1;
        readLocation(locationRow);
        int objectiveId = canvas.gameState.getMemoUpdateCount() - 1;
        readObjective(objectiveId);
        createMap(sceneGraph, resourceNames);
        createSolvedCount(canvas);
        createBackButton();
        sceneGraph.startFade(1);
    }

    /** Attach the map, its two banners with their text and the room icon. */
    private void createMap(SceneGraph sceneGraph, String[] resourceNames) {
        mapSprites[MAP] = ImageSprite.create(resources.image(resourceNames[0 + mapImageIndex]));
        // The map is centered. Its children use x relative to its center.
        ((ImageSprite)mapSprites[MAP]).setAlignment(1);
        sceneGraph.addChildAt(mapSprites[MAP], 120, 0);
        int mapHalfWidth = mapSprites[MAP].getWidth() / 2;

        mapSprites[LOCATION_BANNER] = ImageSprite.create(resources.image("map_basyo.gif"));
        mapSprites[MAP].addChildAt(mapSprites[LOCATION_BANNER], 66 - mapHalfWidth, 1);
        mapSprites[OBJECTIVE_BANNER] = ImageSprite.create(resources.image("map_mokuteki.gif"));
        int objectiveX = (240 - mapSprites[OBJECTIVE_BANNER].getWidth() - mapSprites[MAP].getWidth()) / 2;
        mapSprites[MAP].addChildAt(mapSprites[OBJECTIVE_BANNER], objectiveX, 192);
        mapSprites[LOCATION_ICON] = ImageSprite.create(resources.image("i_mapico.gif"));
        mapSprites[MAP].addChildAt(mapSprites[LOCATION_ICON], iconPosition[0] - mapHalfWidth, iconPosition[1]);

        TextLabel location = bannerLabels[LOCATION_TEXT];
        location.setText(locationName);
        int locationX = (mapSprites[LOCATION_BANNER].getWidth() - location.getWidth()) / 2;
        mapSprites[LOCATION_BANNER].addChildAt(location, locationX, location.getHeight() / 2 - 2);
        TextLabel objective = bannerLabels[OBJECTIVE_TEXT];
        objective.setText(objectiveText);
        int objectiveTextX = (mapSprites[OBJECTIVE_BANNER].getWidth() - objective.getWidth()) / 2;
        mapSprites[OBJECTIVE_BANNER].addChildAt(objective, objectiveTextX, 6);
    }

    /** Attach the solved-puzzle label and the number of solved puzzles. */
    private void createSolvedCount(GameCanvas canvas) {
        int mapHalfWidth = mapSprites[MAP].getWidth() / 2;
        mapSprites[SOLVED_LABEL] = ImageSprite.create(resources.image("i_toketa.gif"));
        mapSprites[MAP].addChildAt(mapSprites[SOLVED_LABEL], 164 - mapHalfWidth, 220);
        solvedCount = BitmapNumber.create(resources.image("font7.gif"), 9, 12, 10, 0);
        mapSprites[MAP].addChildAt(solvedCount, 209 - mapHalfWidth, 221);
        ((BitmapNumber)solvedCount).setAlignment(0);
        ((BitmapNumber)solvedCount).setText(Integer.toString(canvas.saveData.getSolvedPuzzleCount()));
    }

    /** Attach the highlighted back button and its cursor to the map. */
    private void createBackButton() {
        backButton[0] = ImageSprite.create(GameCanvas.commonResources.image("i_back.gif"));
        backButton[1] = ImageSprite.copyImagePlacement((ImageSprite)backButton[0]);
        ((ImageSprite)backButton[0]).setSourceRegion(0, 0, 40, 15);
        ((ImageSprite)backButton[1]).setSourceRegion(40, 0, 40, 15);
        int buttonX = mapSprites[MAP].getWidth() / 2 - backButton[0].getWidth() - 22;
        int buttonY = mapSprites[MAP].getHeight() - backButton[0].getHeight() - 9;
        mapSprites[MAP].addChildAt(backButton[1], buttonX, buttonY);
        mapSprites[MAP].addChildAt(backButton[0], buttonX, buttonY);
        backCursor = ImageSprite.create(GameCanvas.commonResources.image("i_cur.gif"));
        ((ImageSprite)backCursor).setFlipMode(5);
        backCursorX = buttonX - 17;
        backCursorY = buttonY + 2;
        mapSprites[MAP].addChildAt(backCursor, backCursorX, backCursorY);
    }

    @Override
    public final boolean update(GameCanvas canvas) {
        SceneGraph sceneGraph = canvas.sceneGraph;
        switch (state) {
            case STATE_ENTERING:
                if (sceneGraph.fadeState == 0) {
                    state = STATE_SHOWING;
                }
                break;
            case STATE_SHOWING:
                GameCanvas.animateCursor((ImageSprite)backCursor, backCursorX, backCursorY, backCursorFrame);
                backCursorFrame++;
                if (canvas.wasKeyPressed(SELECT_KEY) || canvas.wasKeyPressed(BACK_KEY)) {
                    AudioPlayer.play(1, GameCanvas.commonResources.sound("se_004.mld"), 100, 0);
                    state = STATE_LEAVING;
                    sceneGraph.startFade(0);
                }
                break;
            case STATE_LEAVING:
                if (sceneGraph.fadeState == 2) {
                    canvas.queueScene(RoomScene.getInstance());
                }
                break;
            default:
                break;
        }

        return true;
    }

    /** Detach every sprite and release the map resources. */
    @Override
    public final void leave(GameCanvas canvas) {
        if (backCursor != null) {
            backCursor.detach();
            backCursor = null;
        }

        for (int index = backButton.length - 1; index >= 0; index--) {
            if (backButton[index] != null) {
                backButton[index].detach();
                backButton[index] = null;
            }
        }

        if (solvedCount != null) {
            solvedCount.detach();
            solvedCount = null;
        }

        for (int index = bannerLabels.length - 1; index >= 0; index--) {
            if (bannerLabels[index] != null) {
                bannerLabels[index].detach();
                bannerLabels[index] = null;
            }
        }

        for (int index = OBJECTIVE_BANNER; index >= MAP; index--) {
            if (mapSprites[index] != null) {
                canvas.sceneGraph.removeChild(mapSprites[index]);
                mapSprites[index].detach();
                mapSprites[index] = null;
            }
        }

        try {
            resources.release();
        } catch (Exception ignored) {
            // The original ignores a failed release and drops the archive.
        }

        resources = null;
    }

    /**
     * Read a map.dat row of image number, location name and icon x and y.
     *
     * Rows end with CRLF. An invalid row selects the first row.
     */
    private void readLocation(int row) {
        String[] rows = GameStrings.splitTerminated(new String(resources.data("map.dat")), "\r\n");
        if (row < 0 || row >= rows.length) {
            // "The current-location value is invalid:" The original builds
            // this diagnostic and discards it.
            new StringBuffer().append("現在地の値が不正です:").append(row).toString();
            row = 0;
        }

        String[] columns = GameStrings.splitAll(rows[row], ",");
        mapImageIndex = Integer.valueOf(columns[0]) - 1;
        locationName = columns[1];
        iconPosition[0] = Integer.valueOf(columns[2]);
        iconPosition[1] = Integer.valueOf(columns[3]);
    }

    /** Read one CRLF-terminated target.dat line. An invalid ID uses line 0. */
    private void readObjective(int objectiveId) {
        String[] lines = GameStrings.splitTerminated(new String(resources.data("target.dat")), "\r\n");
        if (objectiveId < 0 || objectiveId >= lines.length) {
            // "The objective ID value is invalid:" The original builds this
            // diagnostic and discards it.
            new StringBuffer().append("目的IDの値が不正です:").append(objectiveId).toString();
            objectiveId = 0;
        }

        objectiveText = lines[objectiveId];
    }
}
