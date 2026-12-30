package infrastructure.drivenadapters.ui;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import domain.model.game.GameMap;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.model.map.Region;
import domain.model.pathfinding.GridPoint;
import domain.model.text.GameText;
import domain.model.time.DayPeriod;
import domain.model.time.TimeOfDay;
import domain.usecase.animal.PetUseCase;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.object.WorldObjectUseCase;
import domain.usecase.tile.InteractiveTileUseCase;
import domain.usecase.vehicle.TruckUseCase;
import domain.usecase.view.gateway.ScreenView;

import infrastructure.drivenadapters.render.SpriteRepository;

/**
 * Multi-panel explored map overlay matching the game's rounded sub-window
 * style (like CharacterScreen): the map and progress bar on the left, and
 * environment info, current goal, and icon legend with counts on the right.
 */
public class WorldMapScreen implements Screen {

    // Outer margins and gutter, aligned to the 960x576 game screen
    private static final int MARGIN_X = 48;
    private static final int MARGIN_Y = 32;
    private static final int GUTTER = 16;
    private static final int LEFT_WIDTH = 516;
    private static final int RIGHT_WIDTH = 332;
    private static final int TOTAL_HEIGHT = 512;
    private static final int INFO_HEIGHT = 176;
    private static final int GOAL_HEIGHT = 112;
    private static final int LEGEND_HEIGHT = TOTAL_HEIGHT - INFO_HEIGHT - GOAL_HEIGHT - GUTTER * 2;

    // Inner layout
    private static final int PADDING = 22;
    private static final int MAP_HEADER_HEIGHT = 52;
    private static final int MAP_FOOTER_HEIGHT = 38;
    private static final int PROGRESS_HEIGHT = 10;
    private static final int MAX_TILE_PIXELS = 24;
    private static final int DOT = 6;
    private static final int ARROW = 7;
    private static final int ICON = 16;
    private static final int INFO_FIRST_ICON = 24;
    private static final int INFO_STEP = 36;
    private static final int LEGEND_PADDING = 18;
    private static final int LEGEND_COL_GAP = 24;
    private static final int LEGEND_STEP = 31;
    private static final int LEGEND_ARROW = 6;
    private static final int NOT_COUNTED = -1;

    // Typography and colours
    private static final float TITLE_FONT = 28f;
    private static final float INFO_FONT = 24f;
    private static final float GOAL_TITLE_FONT = 24f;
    private static final float GOAL_BODY_FONT = 21f;
    private static final float LEGEND_FONT = 20f;
    private static final float HINT_FONT = 19f;
    private static final Color MAP_BORDER = new Color(140, 150, 170);
    private static final Color DIVIDER = new Color(255, 255, 255, 65);
    private static final Color MUTED = new Color(185, 196, 214);
    private static final Color GOAL_GOLD = new Color(255, 214, 92);
    private static final Color PROGRESS_FILL = new Color(90, 220, 130);
    private static final Color PROGRESS_TRACK = new Color(28, 34, 44);
    private static final float BREEZE_THRESHOLD = 0.08f;
    private static final float STRONG_WIND_THRESHOLD = 0.55f;

    private final ScreenView game;
    private final int[] colors;
    private BufferedImage terrain;
    private BufferedImage overlay;
    private OverlayKey paintedKey;
    private int paintedMap = -1;
    private int paintedCols;
    private int paintedRows;

    /**
     * @param game    what to draw, not null
     * @param sprites tile pictures used to compute average ground colours, not null
     */
    public WorldMapScreen(ScreenView game, SpriteRepository sprites) {
        this.game = game;
        this.colors = MapColors.tileColors(sprites);
    }

    @Override
    public void draw(Graphics2D g2) {
        int map = game.world().currentMap();
        GridSize size = game.tileMap().size(map);
        OverlayKey key = overlayKey(map, size);
        if (overlay == null || !key.equals(paintedKey)) {
            paintOverlay(g2.getFont(), map, size, key);
        }
        g2.drawImage(overlay, 0, 0, null);
    }

    private void paintOverlay(Font font, int map, GridSize size, OverlayKey key) {
        Graphics2D canvas = blankOverlay();
        canvas.setFont(font);
        UiDraw.subWindow(canvas, mapFrame());
        UiDraw.subWindow(canvas, infoFrame());
        UiDraw.subWindow(canvas, goalFrame());
        UiDraw.subWindow(canvas, legendFrame());

        drawMapPanel(canvas, map, size, key.percent());
        drawInfoPanel(canvas, infoFrame(), size);
        drawGoalPanel(canvas, goalFrame());
        drawLegendPanel(canvas, legendFrame(), countEntities(map));
        canvas.dispose();
        paintedKey = key;
    }

    private Graphics2D blankOverlay() {
        int width = game.dimensions().screenWidth();
        int height = game.dimensions().screenHeight();
        if (overlay == null || overlay.getWidth() != width || overlay.getHeight() != height) {
            overlay = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        }
        Graphics2D canvas = overlay.createGraphics();
        canvas.setComposite(AlphaComposite.Clear);
        canvas.fillRect(0, 0, width, height);
        canvas.setComposite(AlphaComposite.SrcOver);
        return canvas;
    }

    private void drawMapPanel(Graphics2D g2, int map, GridSize size, int percent) {
        Rectangle frame = mapFrame();
        Rectangle area = mapArea(frame, size);
        drawMapHeader(g2, frame, map, percent);
        drawTerrain(g2, map, size, area);
        drawDots(g2, map, size, area);
        drawTruck(g2, size, area);
        drawGoal(g2, map, size, area);
        drawPlayer(g2, size, area);
        drawProgressBar(g2, frame, percent);
    }

    private OverlayKey overlayKey(int map, GridSize size) {
        int tile = game.dimensions().tileSize();
        int explored = game.explored().exploredCount(map, size.columns(), size.rows());
        int total = size.columns() * size.rows();
        int percent = total > 0 ? Math.min(100, (explored * 100) / total) : 0;
        TimeOfDay time = game.clock().time();
        int windTier = windTier(game.weather().wind(time).strength());
        String objective = game.guide().objective().orElse("");
        int goalHash = game.guide().target().map(Object::hashCode).orElse(0);
        int textHash = GameText.MAP_CLOSE_HINT.text().hashCode() * 31 + GameText.MAP_GOAL_TITLE.text().hashCode();
        return new OverlayKey(map, size.columns(), size.rows(), explored, percent,
                (game.player().worldX() + tile / 2) / tile,
                (game.player().worldY() + tile / 2) / tile,
                game.player().direction(),
                time.minuteOfDay(),
                game.quests().knowsTheTime(),
                game.weather().isRaining(),
                windTier,
                objective,
                goalHash,
                entitySignature(map),
                textHash);
    }

    private int entitySignature(int map) {
        int hash = 1;
        for (ItemUseCase itemUseCase : game.world().objectsHere()) {
            if (itemUseCase != null && isSeen(map, itemUseCase)) {
                hash = hash * 31 + itemUseCase.worldX() * 17 + itemUseCase.worldY() + (itemUseCase.isSolid() ? 1 : 0);
            }
        }
        for (EntityUseCase person : game.world().npcsHere()) {
            if (person != null && isSeen(map, person)) {
                hash = hash * 31 + person.worldX() * 17 + person.worldY();
            }
        }
        hash = hash * 31 + TruckUseCase.in(game.world()).map(truck -> truck.worldX() * 17 + truck.worldY()).orElse(0);
        for (EntityUseCase monster : game.world().monstersHere()) {
            if (monster != null && (monster.isOnPlayersSide() || isSeen(map, monster))) {
                hash = hash * 31 + monster.worldX() * 17 + monster.worldY()
                        + (monster.isOnPlayersSide() ? 3 : 0);
            }
        }
        return hash;
    }

    private static int windTier(float strength) {
        if (strength >= STRONG_WIND_THRESHOLD) {
            return 2;
        }
        return strength >= BREEZE_THRESHOLD ? 1 : 0;
    }

    Rectangle mapFrame() {
        return new Rectangle(MARGIN_X, MARGIN_Y, LEFT_WIDTH, TOTAL_HEIGHT);
    }

    Rectangle infoFrame() {
        return new Rectangle(MARGIN_X + LEFT_WIDTH + GUTTER, MARGIN_Y, RIGHT_WIDTH, INFO_HEIGHT);
    }

    Rectangle goalFrame() {
        return new Rectangle(MARGIN_X + LEFT_WIDTH + GUTTER, MARGIN_Y + INFO_HEIGHT + GUTTER, RIGHT_WIDTH, GOAL_HEIGHT);
    }

    Rectangle legendFrame() {
        int y = MARGIN_Y + INFO_HEIGHT + GOAL_HEIGHT + GUTTER * 2;
        return new Rectangle(MARGIN_X + LEFT_WIDTH + GUTTER, y, RIGHT_WIDTH, LEGEND_HEIGHT);
    }

    Rectangle mapArea(Rectangle mapFrame, GridSize size) {
        int availableW = mapFrame.width - PADDING * 2;
        int availableH = mapFrame.height - MAP_HEADER_HEIGHT - MAP_FOOTER_HEIGHT;
        int tilePx = Math.max(1, Math.min(MAX_TILE_PIXELS,
                Math.min(availableW / size.columns(), availableH / size.rows())));
        int drawW = size.columns() * tilePx;
        int drawH = size.rows() * tilePx;
        int x = mapFrame.x + (mapFrame.width - drawW) / 2;
        int y = mapFrame.y + MAP_HEADER_HEIGHT + (availableH - drawH) / 2;
        return new Rectangle(x, y, drawW, drawH);
    }

    /** Returns true if every label and count fits comfortably inside a legend column. */
    boolean legendFits(Graphics2D g2) {
        Font before = g2.getFont();
        g2.setFont(before.deriveFont(Font.PLAIN, LEGEND_FONT));
        int colWidth = (legendFrame().width - LEGEND_PADDING * 2 - LEGEND_COL_GAP) / 2;
        int textRoom = colWidth - ICON - 6;
        boolean fits = true;
        for (String label : legendLabels()) {
            int needed = g2.getFontMetrics().stringWidth(label + " 99");
            if (needed > textRoom) {
                fits = false;
            }
        }
        g2.setFont(before);
        return fits;
    }

    private void drawMapHeader(Graphics2D g2, Rectangle frame, int map, int percent) {
        int baselineY = frame.y + 36;
        MapIcons.drawPin(g2, frame.x + PADDING, baselineY - 15, ICON);
        g2.setFont(g2.getFont().deriveFont(Font.PLAIN, TITLE_FONT));
        g2.setColor(Color.white);
        g2.drawString(placeName(map), frame.x + PADDING + ICON + 8, baselineY);

        String explored = GameText.MAP_EXPLORED.formatted(percent);
        g2.setFont(g2.getFont().deriveFont(Font.PLAIN, INFO_FONT));
        g2.setColor(PROGRESS_FILL);
        g2.drawString(explored, UiDraw.rightAlignedX(g2, explored, frame.x + frame.width - PADDING), baselineY);

        g2.setColor(DIVIDER);
        g2.setStroke(new BasicStroke(1));
        g2.drawLine(frame.x + PADDING, frame.y + MAP_HEADER_HEIGHT - 8,
                frame.x + frame.width - PADDING, frame.y + MAP_HEADER_HEIGHT - 8);
    }

    // Out in the world, the part of it the player is in
    private String placeName(int map) {
        int tile = game.dimensions().tileSize();
        return Optional.of(new GridPoint((game.player().worldX() + tile / 2) / tile,
                (game.player().worldY() + tile / 2) / tile)).filter(here -> map == GameMap.WORLD.ordinal())
                .flatMap(Region::at).map(Region::title).map(GameText::text).orElseGet(() -> GameText.mapName(map));
    }

    private void drawProgressBar(Graphics2D g2, Rectangle frame, int percent) {
        int barX = frame.x + PADDING;
        int barW = frame.width - PADDING * 2;
        int barY = frame.y + frame.height - 24;
        g2.setColor(PROGRESS_TRACK);
        g2.fillRect(barX, barY, barW, PROGRESS_HEIGHT);
        int fillW = (barW * percent) / 100;
        if (fillW > 0) {
            g2.setColor(PROGRESS_FILL);
            g2.fillRect(barX, barY, fillW, PROGRESS_HEIGHT);
        }
        g2.setColor(MAP_BORDER);
        g2.setStroke(new BasicStroke(1));
        g2.drawRect(barX, barY, barW, PROGRESS_HEIGHT);
    }

    private void drawTerrain(Graphics2D g2, int map, GridSize size, Rectangle area) {
        paintTerrain(map, size);

        g2.setColor(MapColors.UNSEEN_COLOR);
        g2.fillRect(area.x, area.y, area.width, area.height);

        Object interpolation = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g2.drawImage(terrain, area.x, area.y, area.width, area.height, null);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, interpolation == null
                ? RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR : interpolation);

        g2.setColor(MAP_BORDER);
        g2.setStroke(new BasicStroke(2));
        g2.drawRect(area.x - 1, area.y - 1, area.width + 2, area.height + 2);
    }

    private void paintTerrain(int map, GridSize size) {
        paintedMap = map;
        paintedCols = size.columns();
        paintedRows = size.rows();
        if (terrain == null || terrain.getWidth() != paintedCols || terrain.getHeight() != paintedRows) {
            terrain = new BufferedImage(paintedCols, paintedRows, BufferedImage.TYPE_INT_RGB);
        }
        for (int row = 0; row < paintedRows; row++) {
            for (int col = 0; col < paintedCols; col++) {
                boolean seen = game.explored().isExplored(map, col, row);
                int rgb = seen ? colors[game.tileMap().tileAt(map, col, row)] : MapColors.UNSEEN;
                terrain.setRGB(col, row, rgb);
            }
        }
        int tile = game.dimensions().tileSize();
        for (InteractiveTileUseCase tree : game.world().interactiveTilesHere()) {
            if (tree != null && tree.isDestructible()) {
                int col = tree.worldX() / tile;
                int row = tree.worldY() / tile;
                if (col >= 0 && row >= 0 && col < paintedCols && row < paintedRows
                        && game.explored().isExplored(map, col, row)) {
                    terrain.setRGB(col, row, MapColors.DRY_TREE);
                }
            }
        }
    }

    private void drawDots(Graphics2D g2, int map, GridSize size, Rectangle area) {
        for (ItemUseCase itemUseCase : game.world().objectsHere()) {
            if (itemUseCase != null && isSeen(map, itemUseCase)) {
                Point at = toScreen(size, area, itemUseCase.worldX(), itemUseCase.worldY());
                if (itemUseCase.isSolid()) {
                    MapIcons.drawComputerMarker(g2, at);
                } else {
                    drawDot(g2, at, MapColors.THING);
                }
            }
        }
        for (EntityUseCase person : game.world().npcsHere()) {
            if (person != null && isSeen(map, person)) {
                drawDot(g2, toScreen(size, area, person.worldX(), person.worldY()),
                        person instanceof PetUseCase ? MapColors.ANIMAL : MapColors.PERSON);
            }
        }
        for (EntityUseCase monster : game.world().monstersHere()) {
            if (monster != null && monster.isOnPlayersSide()) {
                drawDot(g2, toScreen(size, area, monster.worldX(), monster.worldY()), MapColors.ALLY);
            } else if (monster != null && isSeen(map, monster)) {
                drawDot(g2, toScreen(size, area, monster.worldX(), monster.worldY()),
                        monster.isHostile() ? MapColors.ENEMY : MapColors.ANIMAL);
            }
        }
    }

    // Nobody forgets where they left it: it is there even if the place has not been seen
    private void drawTruck(Graphics2D g2, GridSize size, Rectangle area) {
        TruckUseCase.in(game.world()).filter(truck -> !game.player().isDriving())
                .ifPresent(truck -> MapIcons.drawTruckMarker(g2,
                        toScreen(size, area, truck.worldX() + game.dimensions().tileSize() / 2, truck.worldY()),
                        game.truck().isFixed()));
    }

    private void drawGoal(Graphics2D g2, int map, GridSize size, Rectangle area) {
        int tile = game.dimensions().tileSize();
        game.guide().target().filter(goal -> goal.map() == map).ifPresent(goal -> {
            Point at = toScreen(size, area, goal.col() * tile, goal.row() * tile);
            MapIcons.drawGoalMarker(g2, at);
        });
    }

    private void drawPlayer(Graphics2D g2, GridSize size, Rectangle area) {
        Point center = toScreen(size, area, game.player().worldX(), game.player().worldY());
        Object smooth = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        MapIcons.drawPlayerArrow(g2, center, game.player().direction(), ARROW);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, smooth == null
                ? RenderingHints.VALUE_ANTIALIAS_DEFAULT : smooth);
    }

    private void drawInfoPanel(Graphics2D g2, Rectangle frame, GridSize size) {
        TimeOfDay time = game.clock().time();
        float wind = game.weather().wind(time).strength();
        Rectangle icon = new Rectangle(frame.x + PADDING, frame.y + INFO_FIRST_ICON, ICON, ICON);
        g2.setFont(g2.getFont().deriveFont(Font.PLAIN, INFO_FONT));

        MapIcons.drawTime(g2, time.period(), icon);
        drawInfo(g2, icon, game.quests().knowsTheTime() ? time.toString() : "--:--");
        drawInfoAside(g2, icon, periodName(time.period()));

        icon.y += INFO_STEP;
        drawWeather(g2, icon);

        icon.y += INFO_STEP;
        MapIcons.drawWind(g2, wind, icon);
        drawInfo(g2, icon, windName(wind));

        icon.y += INFO_STEP;
        MapIcons.drawPin(g2, icon.x, icon.y + 2, ICON);
        int tile = game.dimensions().tileSize();
        drawInfo(g2, icon, "X: " + (game.player().worldX() + tile / 2) / tile
                + "  Y: " + (game.player().worldY() + tile / 2) / tile);
        drawInfoAside(g2, icon, size.columns() + "x" + size.rows());
    }

    private void drawWeather(Graphics2D g2, Rectangle icon) {
        if (game.weather().isRaining()) {
            MapIcons.drawRainCloud(g2, icon.x, icon.y, ICON);
            drawInfo(g2, icon, GameText.MAP_WEATHER_RAIN.text());
        } else {
            MapIcons.drawSun(g2, icon.x, icon.y, ICON);
            drawInfo(g2, icon, GameText.MAP_WEATHER_CLEAR.text());
        }
    }

    // Beside its icon
    private static void drawInfo(Graphics2D g2, Rectangle icon, String text) {
        g2.setColor(Color.white);
        g2.drawString(text, icon.x + ICON + 10, icon.y + ICON);
    }

    // On the same line, against the right side of the panel
    private void drawInfoAside(Graphics2D g2, Rectangle icon, String text) {
        Rectangle frame = infoFrame();
        g2.setColor(MUTED);
        g2.drawString(text, UiDraw.rightAlignedX(g2, text, frame.x + frame.width - PADDING), icon.y + ICON);
    }

    private void drawGoalPanel(Graphics2D g2, Rectangle frame) {
        int x = frame.x + PADDING;
        int y = frame.y + 34;
        MapIcons.drawGoal(g2, x, y - 15, ICON);
        g2.setFont(g2.getFont().deriveFont(Font.PLAIN, GOAL_TITLE_FONT));
        g2.setColor(GOAL_GOLD);
        g2.drawString(GameText.MAP_GOAL_TITLE.text(), x + ICON + 8, y);

        g2.setFont(g2.getFont().deriveFont(Font.PLAIN, GOAL_BODY_FONT));
        String objective = game.guide().objective().orElse(GameText.MAP_NO_GOAL.text());
        int maxWidth = frame.width - PADDING * 2;
        List<String> lines = wrap(g2, objective, maxWidth, 2);
        g2.setColor(game.guide().objective().isPresent() ? Color.white : MUTED);
        int lineY = y + 30;
        for (String line : lines) {
            g2.drawString(line, x, lineY);
            lineY += 24;
        }
    }

    private void drawLegendPanel(Graphics2D g2, Rectangle frame, MapCounts counts) {
        int colWidth = (frame.width - LEGEND_PADDING * 2 - LEGEND_COL_GAP) / 2;
        Rectangle column = new Rectangle(frame.x + LEGEND_PADDING, frame.y + 36, colWidth, LEGEND_STEP);
        g2.setFont(g2.getFont().deriveFont(Font.PLAIN, LEGEND_FONT));
        drawLegendColumn(g2, column, whoFights(counts));
        column.x += colWidth + LEGEND_COL_GAP;
        drawLegendColumn(g2, column, whatElseThereIs(counts));
        drawCloseHint(g2, frame);
    }

    private static List<LegendEntry> whoFights(MapCounts counts) {
        return List.of(
                new LegendEntry(GameText.MAP_LEGEND_YOU, NOT_COUNTED, (g, x, y) -> MapIcons.drawPlayerArrow(g,
                        new Point(x + ICON / 2, y + ICON / 2), Direction.UP, LEGEND_ARROW)),
                new LegendEntry(GameText.MAP_LEGEND_GOAL, NOT_COUNTED, (g, x, y) -> MapIcons.drawGoal(g, x, y, ICON)),
                new LegendEntry(GameText.MAP_LEGEND_ALLY, counts.allies(), (g, x, y) -> MapIcons.drawAlly(g, x, y,
                ICON)),
                new LegendEntry(GameText.MAP_LEGEND_ENEMY, counts.enemies(),
                        (g, x, y) -> MapIcons.drawEnemy(g, x, y, ICON)));
    }

    private static List<LegendEntry> whatElseThereIs(MapCounts counts) {
        return List.of(
                new LegendEntry(GameText.MAP_LEGEND_PEOPLE, counts.people(),
                        (g, x, y) -> MapIcons.drawPerson(g, x, y, ICON)),
                new LegendEntry(GameText.MAP_LEGEND_ANIMAL, counts.animals(),
                        (g, x, y) -> MapIcons.drawAnimal(g, x, y, ICON)),
                new LegendEntry(GameText.MAP_LEGEND_ITEM, counts.items(), (g, x, y) -> MapIcons.drawItem(g, x, y,
                ICON)),
                new LegendEntry(GameText.MAP_LEGEND_COMPUTER, counts.computers(),
                        (g, x, y) -> MapIcons.drawComputer(g, x, y, ICON)));
    }

    // The column is as wide as its rows and as high as one of them; its top is the first baseline
    private static void drawLegendColumn(Graphics2D g2, Rectangle column, List<LegendEntry> entries) {
        int baselineY = column.y;
        for (LegendEntry entry : entries) {
            entry.icon().draw(g2, column.x, baselineY - 14);
            g2.setColor(Color.white);
            g2.drawString(entry.label().text(), column.x + ICON + 6, baselineY);
            if (entry.count() != NOT_COUNTED) {
                String value = String.valueOf(entry.count());
                g2.setColor(MUTED);
                g2.drawString(value, UiDraw.rightAlignedX(g2, value, column.x + column.width), baselineY);
            }
            baselineY += column.height;
        }
    }

    private static void drawCloseHint(Graphics2D g2, Rectangle frame) {
        g2.setColor(DIVIDER);
        g2.setStroke(new BasicStroke(1));
        int dividerY = frame.y + frame.height - 40;
        g2.drawLine(frame.x + PADDING, dividerY, frame.x + frame.width - PADDING, dividerY);
        String hint = GameText.MAP_CLOSE_HINT.text();
        g2.setFont(g2.getFont().deriveFont(Font.PLAIN, HINT_FONT));
        g2.setColor(MUTED);
        int hintX = frame.x + (frame.width - g2.getFontMetrics().stringWidth(hint)) / 2;
        g2.drawString(hint, hintX, frame.y + frame.height - 16);
    }

    // Allies are known wherever they are; the rest, only where the player has been
    private MapCounts countEntities(int map) {
        List<ItemUseCase> things = seen(map, game.world().objectsHere());
        List<EntityUseCase> people = seen(map, game.world().npcsHere());
        List<EntityUseCase> monsters = seen(map, game.world().monstersHere()).stream()
                .filter(monster -> !monster.isOnPlayersSide()).toList();
        int allies = count(Arrays.asList(game.world().monstersHere()),
                monster -> monster != null && monster.isOnPlayersSide());
        int computers = count(things, ItemUseCase::isSolid);
        int pets = count(people, PetUseCase.class::isInstance);
        int enemies = count(monsters, EntityUseCase::isHostile);
        return new MapCounts(allies, enemies, people.size() - pets, pets + monsters.size() - enemies,
                things.size() - computers, computers);
    }

    private <T extends WorldObjectUseCase> List<T> seen(int map, T[] places) {
        return Arrays.stream(places).filter(thing -> thing != null && isSeen(map, thing)).toList();
    }

    private static <T> int count(List<T> things, Predicate<T> which) {
        return (int) things.stream().filter(which).count();
    }

    private boolean isSeen(int map, WorldObjectUseCase thing) {
        int tile = game.dimensions().tileSize();
        int col = (thing.worldX() + tile / 2) / tile;
        int row = (thing.worldY() + tile / 2) / tile;
        return game.explored().isExplored(map, col, row);
    }

    private Point toScreen(GridSize size, Rectangle area, int worldX, int worldY) {
        int tile = game.dimensions().tileSize();
        double half = tile / 2.0;
        int x = area.x + (int) Math.round((worldX + half) * area.width / (size.columns() * (double) tile));
        int y = area.y + (int) Math.round((worldY + half) * area.height / (size.rows() * (double) tile));
        return new Point(clamp(x, area.x, area.x + area.width - 1),
                clamp(y, area.y, area.y + area.height - 1));
    }

    private static String periodName(DayPeriod period) {
        return switch (period) {
            case DAWN -> GameText.MAP_PERIOD_DAWN.text();
            case DAY -> GameText.MAP_PERIOD_DAY.text();
            case DUSK -> GameText.MAP_PERIOD_DUSK.text();
            case NIGHT -> GameText.MAP_PERIOD_NIGHT.text();
        };
    }

    private static String windName(float strength) {
        if (strength >= STRONG_WIND_THRESHOLD) {
            return GameText.MAP_WIND_STRONG.text();
        }
        return (strength >= BREEZE_THRESHOLD ? GameText.MAP_WIND_BREEZE : GameText.MAP_WIND_CALM).text();
    }

    private static List<String> legendLabels() {
        return List.of(
                GameText.MAP_LEGEND_YOU.text(),
                GameText.MAP_LEGEND_GOAL.text(),
                GameText.MAP_LEGEND_ALLY.text(),
                GameText.MAP_LEGEND_ENEMY.text(),
                GameText.MAP_LEGEND_PEOPLE.text(),
                GameText.MAP_LEGEND_ANIMAL.text(),
                GameText.MAP_LEGEND_ITEM.text(),
                GameText.MAP_LEGEND_COMPUTER.text());
    }

    private static List<String> wrap(Graphics2D g2, String text, int maxWidth, int maxLines) {
        List<String> lines = new ArrayList<>();
        for (String paragraph : text.split("\n")) {
            StringBuilder current = new StringBuilder();
            for (String word : paragraph.split(" ")) {
                String candidate = current.isEmpty() ? word : current + " " + word;
                if (!current.isEmpty() && g2.getFontMetrics().stringWidth(candidate) > maxWidth) {
                    lines.add(current.toString());
                    if (lines.size() == maxLines) {
                        return lines;
                    }
                    current.setLength(0);
                    current.append(word);
                } else {
                    current.setLength(0);
                    current.append(candidate);
                }
            }
            if (!current.isEmpty()) {
                lines.add(current.toString());
                if (lines.size() == maxLines) {
                    return lines;
                }
            }
        }
        return lines;
    }

    private static void drawDot(Graphics2D g2, Point at, Color color) {
        g2.setColor(Color.black);
        g2.fillRect(at.x - DOT / 2 - 1, at.y - DOT / 2 - 1, DOT + 2, DOT + 2);
        g2.setColor(color);
        g2.fillRect(at.x - DOT / 2, at.y - DOT / 2, DOT, DOT);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    @FunctionalInterface
    private interface IconPainter {
        void draw(Graphics2D g2, int x, int y);
    }

    private record LegendEntry(GameText label, int count, IconPainter icon) {
    }

    private record MapCounts(int allies, int enemies, int people, int animals, int items, int computers) {
    }

    private record OverlayKey(int map, int cols, int rows, int explored, int percent,
                              int playerCol, int playerRow, Direction direction,
                              int minuteOfDay, boolean knowsTime, boolean raining, int windTier,
                              String objective, int goalHash, int entities, int textHash) {
    }
}
