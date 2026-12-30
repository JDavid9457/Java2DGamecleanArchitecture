package infrastructure.drivenadapters.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.List;

import domain.model.character.Inventory;
import domain.model.geometry.Box;
import domain.model.text.GameText;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.input.UiStateUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.view.gateway.ScreenView;

import infrastructure.drivenadapters.render.SpriteRepository;

/**
 * The 5x4 item grid of an entity (the player or the merchant), with an
 * optional cursor and the description of the selected item.
 */
public class InventoryPanel {

    private static final Color EQUIPPED_BACKGROUND = new Color(240, 190, 90);
    private static final float DESCRIPTION_FONT_SIZE = 28f;
    private static final int DESCRIPTION_LINE_HEIGHT = 32;
    private static final int PADDING = 20;
    private static final int ROUNDING = 10;
    private static final int CURSOR_STROKE = 3;
    // Pixels between two slots
    private static final int SLOT_GAP = 3;
    // Positions and sizes, in tiles. The player's grid is on the right, the merchant's on the left
    private static final int PLAYER_FRAME_COL = 12;
    private static final int MERCHANT_FRAME_COL = 2;
    private static final int FRAME_WIDTH = 6;
    private static final int FRAME_HEIGHT = 5;
    private static final int DESCRIPTION_HEIGHT = 3;
    private static final int SLOTS = 20;
    // The name and two lines of text fit in the description box
    private static final int DESCRIPTION_LINES = 3;
    // The count of a stack of alike items
    private static final float AMOUNT_FONT_SIZE = 22f;
    private static final int AMOUNT_MARGIN = 2;
    private static final int AMOUNT_EDGE = 2;
    // The line with the keys, under the description
    private static final float HELP_FONT_SIZE = 20f;
    private static final int HELP_BASELINE = 30;
    private static final Color MARK = new Color(255, 214, 92);

    private final ScreenView game;
    private final SpriteRepository sprites;

    public InventoryPanel(ScreenView game, SpriteRepository sprites) {
        this.game = game;
        this.sprites = sprites;
    }

    /**
     * @param owner      whose items to show (the player's grid is on the right, any other on the left)
     * @param showCursor true to show the cursor and the selected item's description
     */
    public void draw(Graphics2D g2, EntityUseCase owner, boolean showCursor) {
        draw(g2, owner, owner.inventory().items(), showCursor);
    }

    /**
     * The player's grid with something more than the bag in it.
     *
     * @param items what is seen in it, in order, not null
     */
    void drawForSale(Graphics2D g2, List<ItemUseCase> items) {
        draw(g2, game.player(), items, true);
    }

    private void draw(Graphics2D g2, EntityUseCase owner, List<ItemUseCase> items, boolean showCursor) {
        int tile = game.dimensions().tileSize();
        boolean isPlayer = owner == game.player();
        int frameX = tile * (isPlayer ? PLAYER_FRAME_COL : MERCHANT_FRAME_COL);
        Rectangle frame = new Rectangle(frameX, tile, tile * FRAME_WIDTH, tile * FRAME_HEIGHT);

        UiDraw.subWindow(g2, frame);
        drawItems(g2, owner, items, frame);

        if (showCursor) {
            int col = isPlayer ? game.ui().playerSlotCol : game.ui().merchantSlotCol;
            int row = isPlayer ? game.ui().playerSlotRow : game.ui().merchantSlotRow;
            drawCursor(g2, frame, new Point(col, row));
            drawDescription(g2, items, frame, UiStateUseCase.itemIndexOnSlot(col, row));
        }
    }

    private void drawItems(Graphics2D g2, EntityUseCase owner, List<ItemUseCase> items, Rectangle frame) {
        for (int i = 0; i < Math.min(items.size(), SLOTS); i++) {
            ItemUseCase itemUseCase = items.get(i);
            Point slot = slotPosition(frame, new Point(i % UiStateUseCase.INVENTORY_COLUMNS,
                    i / UiStateUseCase.INVENTORY_COLUMNS));

            if (owner.isEquipped(itemUseCase)) {
                g2.setColor(EQUIPPED_BACKGROUND);
                g2.fillRoundRect(slot.x, slot.y, game.dimensions().tileSize(), game.dimensions().tileSize(), ROUNDING,
                        ROUNDING);
            }
            g2.drawImage(sprites.image(itemUseCase.image()), slot.x, slot.y, null);
            drawAmount(g2, itemUseCase.amount(), slot);
            drawMark(g2, itemUseCase.mark(), slot);
        }
    }

    // How many share the slot, small in its bottom-right corner, with a dark edge so it reads on any picture
    private void drawAmount(Graphics2D g2, int amount, Point slot) {
        if (amount < 2) {
            return;
        }
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, AMOUNT_FONT_SIZE));
        String text = String.valueOf(amount);
        int tile = game.dimensions().tileSize();
        int x = slot.x + tile - g2.getFontMetrics().stringWidth(text) - AMOUNT_MARGIN;
        int y = slot.y + tile - AMOUNT_MARGIN;
        g2.setColor(Color.black);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                g2.drawString(text, x + dx * AMOUNT_EDGE, y + dy * AMOUNT_EDGE);
            }
        }
        g2.setColor(Color.white);
        g2.drawString(text, x, y);
    }

    // "+2" in the top left corner of an improved weapon
    private static void drawMark(Graphics2D g2, String mark, Point slot) {
        if (!mark.isEmpty()) {
            g2.setFont(g2.getFont().deriveFont(Font.BOLD, AMOUNT_FONT_SIZE));
            g2.setColor(MARK);
            g2.drawString(mark, slot.x + AMOUNT_MARGIN, slot.y + g2.getFontMetrics().getAscent() - AMOUNT_MARGIN);
        }
    }

    private void drawCursor(Graphics2D g2, Rectangle frame, Point slot) {
        Point at = slotPosition(frame, slot);
        g2.setColor(Color.white);
        g2.setStroke(new BasicStroke(CURSOR_STROKE));
        g2.drawRoundRect(at.x, at.y, game.dimensions().tileSize(), game.dimensions().tileSize(), ROUNDING, ROUNDING);
    }

    // Description box under the grid, only if the cursor is on an item
    private void drawDescription(Graphics2D g2, List<ItemUseCase> items, Rectangle frame, int itemIndex) {
        g2.setFont(g2.getFont().deriveFont(DESCRIPTION_FONT_SIZE));
        if (itemIndex >= items.size()) {
            return;
        }
        int y = frame.y + frame.height;
        UiDraw.subWindow(g2, new Rectangle(frame.x, y, frame.width, game.dimensions().tileSize() * DESCRIPTION_HEIGHT));
        UiDraw.lines(g2, items.get(itemIndex).description(),
                new Point(frame.x + PADDING, y + game.dimensions().tileSize()), DESCRIPTION_LINE_HEIGHT);
    }

    /** The slots can be clicked, and a line under them says which keys work. Only for the player's own. */
    void drawControls(Graphics2D g2) {
        int tile = game.dimensions().tileSize();
        Rectangle frame = new Rectangle(tile * PLAYER_FRAME_COL, tile, tile * FRAME_WIDTH, tile * FRAME_HEIGHT);
        for (int i = 0; i < game.player().inventory().size(); i++) {
            Point at = slotPosition(frame, new Point(i % UiStateUseCase.INVENTORY_COLUMNS,
                    i / UiStateUseCase.INVENTORY_COLUMNS));
            game.ui().addOptionArea(i, new Box(at.x, at.y, tile, tile));
        }
        Rectangle strip = new Rectangle(frame.x, frame.y + frame.height + tile * DESCRIPTION_HEIGHT, frame.width, tile);
        UiDraw.subWindow(g2, strip);
        String help = GameText.INVENTORY_HELP.text();
        g2.setFont(g2.getFont().deriveFont(HELP_FONT_SIZE));
        int room = strip.width - 2 * PADDING;
        int width = g2.getFontMetrics().stringWidth(help);
        if (width > room) {
            g2.setFont(g2.getFont().deriveFont(HELP_FONT_SIZE * room / width));
        }
        g2.drawString(help, strip.x + (strip.width - g2.getFontMetrics().stringWidth(help)) / 2, strip.y
                + HELP_BASELINE);
    }

    /**
     * True if the text fits in the description box: no more lines than it
     * holds, none wider than the box.
     *
     * @param g2          with the game's font, to measure the text
     * @param description an item's description, not null
     */
    boolean descriptionFits(Graphics2D g2, String description) {
        g2.setFont(g2.getFont().deriveFont(DESCRIPTION_FONT_SIZE));
        String[] lines = description.split("\n");
        int room = game.dimensions().tileSize() * FRAME_WIDTH - 2 * PADDING;
        for (String line : lines) {
            if (g2.getFontMetrics().stringWidth(line.strip()) > room) {
                return false;
            }
        }
        return lines.length <= DESCRIPTION_LINES;
    }

    // Top-left corner (in pixels) of the slot at (col, row)
    private Point slotPosition(Rectangle frame, Point slot) {
        int slotSize = game.dimensions().tileSize() + SLOT_GAP;
        return new Point(frame.x + PADDING + slotSize * slot.x, frame.y + PADDING + slotSize * slot.y);
    }
}
