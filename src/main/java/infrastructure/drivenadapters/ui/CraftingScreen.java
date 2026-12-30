package infrastructure.drivenadapters.ui;

import java.awt.Rectangle;
import java.awt.Point;
import java.awt.Graphics2D;
import java.awt.Color;
import java.util.List;

import domain.model.craft.Ingredient;
import domain.model.craft.Recipe;
import domain.model.game.Sprite;
import domain.model.geometry.Box;
import domain.model.text.GameText;
import domain.usecase.craft.CraftingUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.view.gateway.ScreenView;

import infrastructure.drivenadapters.render.SpriteRepository;

/**
 * The bench where things are made: on the left what can be made, and on the
 * right what the chosen one is and what it takes, in green what is already carried.
 */
public class CraftingScreen implements Screen {

    private static final Color GOLD = new Color(255, 214, 92);
    private static final Color ENOUGH = new Color(124, 232, 140);
    private static final Color MISSING = new Color(255, 120, 104);
    private static final Color CANNOT = new Color(255, 255, 255, 120);
    private static final Color SELECTED = new Color(255, 255, 255, 38);
    private static final Color PLATE = new Color(58, 66, 92);
    private static final Sprite SOLDERING_IRON = Sprite.tile("objects/soldering_iron");
    private static final float TITLE_FONT = 40f;
    private static final float FONT = 30f;
    private static final float SMALL_FONT = 22f;

    // Everything in pixels of the 960x576 screen
    private static final Rectangle WINDOW = new Rectangle(48, 24, 864, 528);
    private static final int TITLE_BASELINE = 78;
    private static final Rectangle FIRST_ROW = new Rectangle(76, 100, 368, 43);
    private static final int ROW_BASELINE = 32;
    private static final int ICON = 40;
    private static final int GAP = 12;
    private static final Rectangle PICTURE = new Rectangle(472, 104, 112, 112);
    private static final int PICTURE_SIZE = 96;
    private static final int DESCRIPTION_BASELINE = 134;
    private static final int LINE_HEIGHT = 32;
    private static final int NEEDS_BASELINE = 262;
    private static final int NEEDS_STEP = 48;
    private static final int RIGHT = 880;
    private static final int NOTICE_BASELINE = 484;
    private static final int HELP_BASELINE = 528;

    private final ScreenView game;
    private final SpriteRepository sprites;

    /**
     * @param game    what to draw, not null
     * @param sprites the images, not null
     */
    public CraftingScreen(ScreenView game, SpriteRepository sprites) {
        this.game = game;
        this.sprites = sprites;
    }

    @Override
    public void draw(Graphics2D g2) {
        UiDraw.subWindow(g2, WINDOW);
        CraftingUseCase crafting = game.crafting();
        g2.setColor(GOLD);
        write(g2, TITLE_FONT, crafting.bench().title().text(), TITLE_BASELINE);
        List<Recipe> recipes = crafting.recipes();
        for (int i = 0; i < recipes.size(); i++) {
            drawRow(g2, recipes.get(i), i);
        }
        if (game.ui().selectedOption < recipes.size()) {
            drawChosen(g2, recipes.get(game.ui().selectedOption));
        }
        g2.setColor(GOLD);
        write(g2, FONT, crafting.notice(), NOTICE_BASELINE);
        g2.setColor(Color.white);
        write(g2, SMALL_FONT, GameText.CRAFT_HELP.text(), HELP_BASELINE);
    }

    private static void write(Graphics2D g2, float font, String text, int baseline) {
        g2.setFont(g2.getFont().deriveFont(font));
        g2.drawString(text, WINDOW.x + (WINDOW.width - g2.getFontMetrics().stringWidth(text)) / 2, baseline);
    }

    private void drawRow(Graphics2D g2, Recipe recipe, int index) {
        Rectangle row = new Rectangle(FIRST_ROW);
        row.y += index * row.height;
        game.ui().addOptionArea(index, new Box(row.x, row.y, row.width, row.height));
        boolean chosen = index == game.ui().selectedOption;
        if (chosen) {
            g2.setColor(SELECTED);
            g2.fillRoundRect(row.x, row.y, row.width, row.height, GAP, GAP);
        }
        g2.drawImage(sprites.image(pictureOf(recipe)), row.x + GAP, row.y + 1, ICON, ICON, null);
        g2.setFont(g2.getFont().deriveFont(FONT));
        Color plain = game.crafting().hasAllFor(recipe) ? Color.white : CANNOT;
        g2.setColor(chosen ? GOLD : plain);
        g2.drawString(nameOf(recipe), row.x + ICON + 2 * GAP, row.y + ROW_BASELINE);
    }

    private Sprite pictureOf(Recipe recipe) {
        return game.crafting().sampleOf(recipe).map(ItemUseCase::image).orElse(SOLDERING_IRON);
    }

    private String nameOf(Recipe recipe) {
        return game.crafting().sampleOf(recipe).map(ItemUseCase::name).orElse(GameText.CRAFT_REPAIR.text());
    }

    private void drawChosen(Graphics2D g2, Recipe recipe) {
        g2.setColor(PLATE);
        g2.fillRoundRect(PICTURE.x, PICTURE.y, PICTURE.width, PICTURE.height, GAP, GAP);
        int margin = (PICTURE.width - PICTURE_SIZE) / 2;
        g2.drawImage(sprites.image(pictureOf(recipe)), PICTURE.x + margin, PICTURE.y + margin, PICTURE_SIZE,
                PICTURE_SIZE, null);
        g2.setColor(Color.white);
        g2.setFont(g2.getFont().deriveFont(FONT));
        String description = game.crafting().sampleOf(recipe).map(ItemUseCase::description)
                .orElse(GameText.CRAFT_REPAIR_DESCRIPTION.text());
        UiDraw.lines(g2, description, new Point(PICTURE.x + PICTURE.width + GAP, DESCRIPTION_BASELINE), LINE_HEIGHT);

        g2.setColor(GOLD);
        g2.drawString(GameText.CRAFT_NEEDS.text(), PICTURE.x, NEEDS_BASELINE);
        for (int i = 0; i < recipe.ingredients().size(); i++) {
            drawIngredient(g2, recipe.ingredients().get(i), NEEDS_BASELINE + (i + 1) * NEEDS_STEP);
        }
    }

    private void drawIngredient(Graphics2D g2, Ingredient ingredient, int baseline) {
        Sprite picture = ingredient.supply().map(AmmoPictures::of)
                .orElseGet(() -> game.crafting().sampleOf(ingredient.item().orElseThrow()).image());
        String name = ingredient.supply().map(supply -> GameText.supplyName(supply).text())
                .orElseGet(() -> game.crafting().sampleOf(ingredient.item().orElseThrow()).name());
        g2.drawImage(sprites.image(picture), PICTURE.x, baseline - ROW_BASELINE, ICON, ICON, null);
        g2.setColor(Color.white);
        g2.drawString(name, PICTURE.x + ICON + GAP, baseline);
        int carried = game.crafting().carried(ingredient);
        String count = carried + "/" + ingredient.amount();
        g2.setColor(carried >= ingredient.amount() ? ENOUGH : MISSING);
        g2.drawString(count, UiDraw.rightAlignedX(g2, count, RIGHT), baseline);
    }
}
