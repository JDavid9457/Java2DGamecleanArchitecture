package infrastructure.drivenadapters.ui;

import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.List;

import domain.model.game.Sprite;
import domain.model.text.GameText;
import domain.model.trade.TradeOption;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.input.TradeInputUseCase;
import domain.usecase.input.UiStateUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.view.gateway.ScreenView;

import infrastructure.drivenadapters.render.SpriteRepository;

/** Merchant screens: choose what to do with them, then the buy or sell grids. */
public class TradeScreen implements Screen {

    private static final MenuCursor CURSOR = new MenuCursor(24);
    // Window of the options, in tiles
    private static final int MENU_COL = 14;
    private static final int MENU_ROW = 4;
    private static final int MENU_WIDTH = 4;
    // Besides one more for each option
    private static final double MENU_MARGIN = 0.5;
    // Hint and coins windows at the bottom, in tiles
    private static final int BOTTOM_ROW = 9;
    private static final int BOTTOM_WIDTH = 6;
    private static final int BOTTOM_HEIGHT = 2;
    private static final int HINT_COL = 2;
    private static final int COINS_COL = 12;
    // Text inside the bottom windows, in pixels
    private static final int TEXT_LEFT = 24;
    private static final int TEXT_BASELINE = 60;
    // Price window next to the selected item, in tiles
    private static final double PRICE_ROW = 5.5;
    private static final double PRICE_WIDTH = 2.5;
    private static final double BUY_PRICE_COL = 5.5;
    private static final int BUY_PRICE_TAIL_COL = 8;
    private static final double SELL_PRICE_COL = 15.5;
    private static final int SELL_PRICE_TAIL_COL = 18;
    // Gold dollar coin and price text inside the price window, in pixels
    private static final Sprite DOLLAR = Sprite.tile("objects/coin_dollar");
    private static final int COIN_LEFT = 10;
    private static final int COIN_TOP = 8;
    private static final int COIN_SIZE = 32;
    private static final int PRICE_RIGHT_MARGIN = 20;
    private static final int PRICE_BASELINE = 34;

    private final ScreenView game;
    private final SpriteRepository sprites;
    private final DialogueScreen dialogue;
    private final InventoryPanel inventory;
    private final BufferedImage coin;

    public TradeScreen(ScreenView game, DialogueScreen dialogue, InventoryPanel inventory, SpriteRepository sprites) {
        this.game = game;
        this.sprites = sprites;
        this.dialogue = dialogue;
        this.inventory = inventory;
        this.coin = sprites.image(DOLLAR);
    }

    @Override
    public void draw(Graphics2D g2) {
        switch (game.ui().subState) {
            case TradeInputUseCase.SELECT -> drawSelect(g2);
            case TradeInputUseCase.BUY -> drawBuy(g2);
            case TradeInputUseCase.SELL -> drawSell(g2);
            default -> {
                // No other pages
            }
        }
    }

    private void drawSelect(Graphics2D g2) {
        dialogue.draw(g2);

        int tile = game.dimensions().tileSize();
        int x = tile * MENU_COL;
        int y = tile * MENU_ROW;
        List<TradeOption> options = game.ui().merchant.options();
        UiDraw.subWindow(g2, new Rectangle(x, y, tile * MENU_WIDTH, (int) (tile * (options.size() + MENU_MARGIN))));
        for (int i = 0; i < options.size(); i++) {
            option(g2, titleOf(options.get(i)).text(), new Point(x + tile, y + tile * (i + 1)), i);
        }
    }

    private static GameText titleOf(TradeOption option) {
        return switch (option) {
            case BUY -> GameText.BUY;
            case SELL -> GameText.SELL;
            case IMPROVE -> GameText.IMPROVE;
            case LEAVE -> GameText.LEAVE;
        };
    }

    private void option(Graphics2D g2, String text, Point at, int optionIndex) {
        CURSOR.option(g2, text, at, game.ui().selectedOption == optionIndex);
    }

    private void drawBuy(Graphics2D g2) {
        inventory.draw(g2, game.player(), false);
        EntityUseCase merchant = game.ui().merchant;
        inventory.draw(g2, merchant, true);
        drawHintAndCoins(g2);

        // Price of the selected item, next to the merchant's grid
        int itemIndex = UiStateUseCase.itemIndexOnSlot(game.ui().merchantSlotCol, game.ui().merchantSlotRow);
        if (itemIndex < merchant.inventory().size()) {
            drawPrice(g2, merchant.inventory().get(itemIndex).price(), BUY_PRICE_COL, BUY_PRICE_TAIL_COL);
        }
    }

    private void drawSell(Graphics2D g2) {
        List<ItemUseCase> forSale = game.player().belongings().forSale();
        inventory.drawForSale(g2, forSale);
        drawHintAndCoins(g2);

        // Sell price (half the buy price), next to the player's grid
        int itemIndex = UiStateUseCase.itemIndexOnSlot(game.ui().playerSlotCol, game.ui().playerSlotRow);
        if (itemIndex < forSale.size()) {
            int price = game.tradeRules().sellPrice(forSale.get(itemIndex).price());
            drawPrice(g2, price, SELL_PRICE_COL, SELL_PRICE_TAIL_COL);
        }
    }

    private void drawHintAndCoins(Graphics2D g2) {
        int tile = game.dimensions().tileSize();
        Rectangle hint = new Rectangle(tile * HINT_COL, tile * BOTTOM_ROW, tile * BOTTOM_WIDTH, tile * BOTTOM_HEIGHT);
        UiDraw.subWindow(g2, hint);
        g2.drawString(GameText.ESC_BACK.text(), hint.x + TEXT_LEFT, hint.y + TEXT_BASELINE);

        Rectangle coins = new Rectangle(hint);
        coins.x = tile * COINS_COL;
        UiDraw.subWindow(g2, coins);
        g2.drawString(GameText.YOUR_COIN.formatted(game.player().wallet().coins()), coins.x + TEXT_LEFT, coins.y
                + TEXT_BASELINE);
    }

    // windowCol and tailCol are in tiles: where the window starts and where the price text ends
    private void drawPrice(Graphics2D g2, int price, double windowCol, int tailCol) {
        int tile = game.dimensions().tileSize();
        int x = (int) (tile * windowCol);
        int y = (int) (tile * PRICE_ROW);
        UiDraw.subWindow(g2, new Rectangle(x, y, (int) (tile * PRICE_WIDTH), tile));
        g2.drawImage(coin, x + COIN_LEFT, y + COIN_TOP, COIN_SIZE, COIN_SIZE, null);

        String text = String.valueOf(price);
        int tailX = tile * tailCol - PRICE_RIGHT_MARGIN;
        g2.drawString(text, UiDraw.rightAlignedX(g2, text, tailX), y + PRICE_BASELINE);
    }
}
