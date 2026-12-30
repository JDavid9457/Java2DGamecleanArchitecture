package infrastructure.drivenadapters.ui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.util.List;
import java.util.Locale;

import domain.usecase.view.gateway.ScreenView;
import domain.model.game.Ammo;
import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.geometry.Box;
import domain.model.item.WeaponStat;
import domain.model.menu.MenuArea;
import domain.model.text.GameText;
import domain.model.workshop.WorkshopRow;
import domain.usecase.item.GunUseCase;
import domain.usecase.item.TuningUseCase;
import domain.usecase.item.WeaponUseCase;
import infrastructure.drivenadapters.render.SpriteRepository;

/**
 * The workshop: the weapon on the bench on the left, with what there is to
 * improve it, and on the right its numbers, each with its level, what it is
 * worth now and what it would be worth one level up.
 */
public class WorkshopScreen implements Screen {

    private static final Color GOLD = new Color(255, 214, 92);
    private static final Color BETTER = new Color(124, 232, 140);
    private static final Color TOO_MUCH = new Color(255, 120, 104);
    private static final Color UNLIT = new Color(255, 255, 255, 60);
    private static final Color SELECTED = new Color(255, 255, 255, 38);
    private static final Color BENCH = new Color(58, 66, 92);
    private static final Color BENCH_EDGE = new Color(126, 142, 184);
    private static final Sprite KIT = Sprite.tile("objects/weapon_kit");
    private static final Sprite SILENCER = Sprite.tile("objects/silencer");
    private static final float TITLE_FONT = 40f;
    private static final float FONT = 30f;
    private static final float SMALL_FONT = 22f;
    // Everything in pixels of the 960x576 screen
    private static final Rectangle WINDOW = new Rectangle(48, 24, 864, 528);
    private static final int TITLE_BASELINE = 78;
    private static final Rectangle STAND = new Rectangle(88, 104, 248, 184);
    private static final int WEAPON_SIZE = 144;
    private static final int NAME_BASELINE = 326;
    private static final int STOCK_TOP = 346;
    private static final int STOCK_STEP = 46;
    private static final int ICON = 40;
    private static final int ROWS_LEFT = 372;
    private static final int ROWS_TOP = 104;
    private static final int ROW_WIDTH = 504;
    private static final int ROW_HEIGHT = 54;
    private static final int ROW_BASELINE = 37;
    private static final int TEXT_LEFT = 12;
    private static final int LEVELS_LEFT = 154;
    private static final int LEVEL_WIDTH = 34;
    private static final int LEVEL_HEIGHT = 16;
    private static final int LEVEL_STEP = 40;
    private static final int LEVEL_TOP = 19;
    private static final int VALUE_LEFT = 290;
    private static final int NOTICE_BASELINE = 476;
    private static final int HELP_BASELINE = 526;
    private static final int ARROW = 12;
    private static final int ARROW_MARGIN = 10;

    private final ScreenView game;
    private final SpriteRepository sprites;

    /**
     * @param game    what to draw, not null
     * @param sprites the images, not null
     */
    public WorkshopScreen(ScreenView game, SpriteRepository sprites) {
        this.game = game;
        this.sprites = sprites;
    }

    @Override
    public void draw(Graphics2D g2) {
        UiDraw.subWindow(g2, WINDOW);
        g2.setColor(GOLD);
        g2.setFont(g2.getFont().deriveFont(TITLE_FONT));
        GameText title = game.workshop().isAtTheShop() ? GameText.ARMORY_TITLE : GameText.WORKSHOP_TITLE;
        drawCentered(g2, title.text(), WINDOW, TITLE_BASELINE);
        game.workshop().weapon().ifPresent(weaponUseCase -> {
            drawBench(g2, weaponUseCase);
            drawStock(g2);
            drawRows(g2, weaponUseCase);
        });
        g2.setColor(GOLD);
        g2.setFont(g2.getFont().deriveFont(FONT));
        drawCentered(g2, game.workshop().notice(), WINDOW, NOTICE_BASELINE);
        g2.setColor(Color.white);
        g2.setFont(g2.getFont().deriveFont(SMALL_FONT));
        drawCentered(g2, GameText.WORKSHOP_HELP.text(), WINDOW, HELP_BASELINE);
    }

    private static void drawCentered(Graphics2D g2, String text, Rectangle in, int baseline) {
        g2.drawString(text, in.x + (in.width - g2.getFontMetrics().stringWidth(text)) / 2, baseline);
    }

    // The weapon, big, between two arrows
    private void drawBench(Graphics2D g2, WeaponUseCase weaponUseCase) {
        g2.setColor(BENCH);
        g2.fillRoundRect(STAND.x, STAND.y, STAND.width, STAND.height, ARROW, ARROW);
        g2.setColor(BENCH_EDGE);
        g2.drawRoundRect(STAND.x, STAND.y, STAND.width, STAND.height, ARROW, ARROW);
        Object before = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g2.drawImage(sprites.image(weaponUseCase.image()), STAND.x + (STAND.width - WEAPON_SIZE) / 2,
                STAND.y + (STAND.height - WEAPON_SIZE) / 2, WEAPON_SIZE, WEAPON_SIZE, null);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                before == null ? RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR : before);
        drawArrow(g2, STAND.x + ARROW_MARGIN, -1);
        drawArrow(g2, STAND.x + STAND.width - ARROW_MARGIN - ARROW, 1);
        g2.setColor(Color.white);
        g2.setFont(g2.getFont().deriveFont(FONT));
        drawCentered(g2, (weaponUseCase.name() + " " + weaponUseCase.mark()).strip(), STAND, NAME_BASELINE);
    }

    private void drawArrow(Graphics2D g2, int left, int side) {
        int middle = STAND.y + STAND.height / 2;
        int tip = side > 0 ? left + ARROW : left;
        int back = side > 0 ? left : left + ARROW;
        g2.setColor(Color.white);
        g2.fillPolygon(new int[] { tip, back, back }, new int[] { middle, middle - ARROW, middle + ARROW }, 3);
        game.ui().addMenuArea(MenuArea.step(0, new Box(left - ARROW_MARGIN, middle - 2 * ARROW,
                ARROW + 2 * ARROW_MARGIN, 4 * ARROW), side));
    }

    // What there is to improve it with: kits, or money and what the armory asks for the chosen row
    private void drawStock(Graphics2D g2) {
        if (game.workshop().isAtTheShop()) {
            drawPrices(g2);
            return;
        }
        drawStock(g2, STOCK_TOP, GameText.WEAPON_KIT, ItemId.WEAPON_KIT);
        drawStock(g2, STOCK_TOP + STOCK_STEP, GameText.SILENCER, ItemId.SILENCER);
    }

    private void drawPrices(Graphics2D g2) {
        int money = game.player().wallet().coins();
        g2.setColor(GOLD);
        drawAmount(g2, STOCK_TOP, GameText.YOUR_MONEY, money);
        List<WorkshopRow> rows = game.workshop().rows();
        if (game.ui().selectedOption < rows.size()) {
            game.workshop().price(rows.get(game.ui().selectedOption)).ifPresent(price -> {
                g2.setColor(price > money ? TOO_MUCH : BETTER);
                drawAmount(g2, STOCK_TOP + STOCK_STEP, GameText.IT_COSTS, price);
            });
        }
    }

    // The amount in the current color, and what it is in white
    private static void drawAmount(Graphics2D g2, int top, GameText name, int coins) {
        g2.setFont(g2.getFont().deriveFont(FONT));
        String amount = "$" + coins;
        g2.drawString(amount, UiDraw.rightAlignedX(g2, amount, STAND.x + STAND.width), top + ICON - TEXT_LEFT);
        g2.setColor(Color.white);
        g2.drawString(name.text(), STAND.x, top + ICON - TEXT_LEFT);
    }

    private void drawStock(Graphics2D g2, int top, GameText name, ItemId id) {
        Sprite picture = id == ItemId.SILENCER ? SILENCER : KIT;
        g2.drawImage(sprites.image(picture), STAND.x, top, ICON, ICON, null);
        g2.setColor(Color.white);
        g2.setFont(g2.getFont().deriveFont(FONT));
        int count = game.workshop().count(id);
        g2.drawString(name.text(), STAND.x + ICON + TEXT_LEFT, top + ICON - TEXT_LEFT);
        g2.setColor(count == 0 ? UNLIT : GOLD);
        String amount = "x" + count;
        g2.drawString(amount, UiDraw.rightAlignedX(g2, amount, STAND.x + STAND.width), top + ICON - TEXT_LEFT);
    }

    private void drawRows(Graphics2D g2, WeaponUseCase weaponUseCase) {
        List<WorkshopRow> rows = game.workshop().rows();
        for (int i = 0; i < rows.size(); i++) {
            Rectangle row = new Rectangle(ROWS_LEFT, ROWS_TOP + i * ROW_HEIGHT, ROW_WIDTH, ROW_HEIGHT);
            game.ui().addOptionArea(i, new Box(row.x, row.y, row.width, row.height));
            if (i == game.ui().selectedOption) {
                g2.setColor(SELECTED);
                g2.fillRoundRect(row.x, row.y, row.width, row.height, ARROW, ARROW);
            }
            g2.setFont(g2.getFont().deriveFont(FONT));
            g2.setColor(i == game.ui().selectedOption ? GOLD : Color.white);
            g2.drawString(titleOf(rows.get(i)), row.x + TEXT_LEFT, row.y + ROW_BASELINE);
            drawRow(g2, weaponUseCase, rows.get(i), row);
        }
    }

    private static String titleOf(WorkshopRow row) {
        return switch (row) {
            case ROUNDS -> GameText.ROUNDS_ROW.text();
            case SILENCER -> GameText.SILENCER.text();
            default -> row.stat().map(stat -> GameText.statName(stat).text()).orElse("");
        };
    }

    private void drawRow(Graphics2D g2, WeaponUseCase weaponUseCase, WorkshopRow row, Rectangle at) {
        switch (row) {
            case ROUNDS -> drawRounds(g2, (GunUseCase) weaponUseCase, at);
            case SILENCER -> drawSilencer(g2, weaponUseCase.tuning().isSilenced(), at);
            default -> row.stat().ifPresent(stat -> drawStat(g2, stat, weaponUseCase.tuning().level(stat), at));
        }
    }

    // Its level in blocks, what it is worth, and in green what it would be worth
    private void drawStat(Graphics2D g2, WeaponStat stat, int level, Rectangle at) {
        for (int i = 0; i < TuningUseCase.MOST; i++) {
            g2.setColor(i < level ? GOLD : UNLIT);
            g2.fillRect(at.x + LEVELS_LEFT + i * LEVEL_STEP, at.y + LEVEL_TOP, LEVEL_WIDTH, LEVEL_HEIGHT);
        }
        String now = valueOf(stat, level);
        int baseline = at.y + ROW_BASELINE;
        g2.setColor(Color.white);
        g2.drawString(now, at.x + VALUE_LEFT, baseline);
        String next = level < TuningUseCase.MOST ? valueOf(stat, level + 1) : GameText.AT_ITS_BEST.text();
        g2.setColor(level < TuningUseCase.MOST ? BETTER : GOLD);
        int right = at.x + at.width - TEXT_LEFT;
        int left = UiDraw.rightAlignedX(g2, next, right);
        g2.drawString(next, left, baseline);
        if (level < TuningUseCase.MOST) {
            int x = left - 2 * ARROW;
            int y = baseline - ARROW;
            g2.fillPolygon(new int[] { x + ARROW, x, x }, new int[] { y, y - ARROW / 2, y + ARROW / 2 }, 3);
        }
    }

    private String valueOf(WeaponStat stat, int level) {
        double value = game.workshop().measure(stat, level);
        return switch (stat) {
            case DAMAGE, POWER -> String.valueOf(Math.round(value));
            case RATE -> GameText.A_SECOND.formatted(String.format(Locale.ROOT, "%.1f", value));
            case RANGE -> GameText.IN_TILES.formatted(String.format(Locale.ROOT, "%.1f", value));
        };
    }

    private void drawRounds(Graphics2D g2, GunUseCase gunUseCase, Rectangle at) {
        Ammo round = game.player().belongings().loadedRound(gunUseCase);
        g2.drawImage(sprites.image(AmmoPictures.of(round)), at.x + LEVELS_LEFT, at.y + (at.height - ICON) / 2, ICON,
                ICON, null);
        g2.setColor(Color.white);
        g2.drawString(GameText.roundsName(round).text(), at.x + LEVELS_LEFT + ICON + TEXT_LEFT, at.y + ROW_BASELINE);
        String count = "x" + game.player().pouch().count(round);
        g2.setColor(GOLD);
        g2.drawString(count, UiDraw.rightAlignedX(g2, count, at.x + at.width - TEXT_LEFT), at.y + ROW_BASELINE);
    }

    private static void drawSilencer(Graphics2D g2, boolean worn, Rectangle at) {
        String state = (worn ? GameText.SILENCER_WORN : GameText.SILENCER_NOT_WORN).text();
        g2.setColor(worn ? BETTER : UNLIT);
        g2.drawString(state, UiDraw.rightAlignedX(g2, state, at.x + at.width - TEXT_LEFT), at.y + ROW_BASELINE);
    }
}
