package infrastructure.drivenadapters.ui;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Optional;

import domain.usecase.view.gateway.ScreenView;
import domain.model.geometry.Box;
import domain.model.save.SlotSummary;
import domain.model.text.GameText;
import domain.usecase.input.SlotsInputUseCase;
import domain.usecase.save.PlayTimeUseCase;
import infrastructure.drivenadapters.save.ThumbnailFiles;

/**
 * The list of saved games: one window per slot with the picture of the
 * world, when it was saved, the time played, the level and the map; Back
 * under them. Slots that cannot be loaded are faded when loading. Saving
 * is done at the old computer, so the list then looks like its green screen.
 */
public class SlotsScreen implements Screen {

    private static final float TITLE_FONT_SIZE = 40f;
    private static final float NAME_FONT_SIZE = 32f;
    private static final float DETAILS_FONT_SIZE = 26f;
    private static final int CURSOR_OFFSET = 30;
    private static final MenuCursor CURSOR = new MenuCursor(CURSOR_OFFSET);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    // Layout, in pixels of the game picture
    private static final int TITLE_Y = 52;
    private static final int FIRST_ROW_Y = 76;
    private static final int ROW_HEIGHT = 120;
    private static final int ROW_GAP = 10;
    private static final int SIDE_MARGIN = 96;
    private static final int PADDING = 12;
    private static final int TEXT_GAP = 24;
    private static final int LINE_HEIGHT = 32;
    private static final int BACK_Y = 540;

    private final ScreenView game;
    private final ThumbnailFiles thumbnails;

    public SlotsScreen(ScreenView game, ThumbnailFiles thumbnails) {
        this.game = game;
        this.thumbnails = thumbnails;
    }

    /** @return the green screen of the computer when saving, the game's usual look when loading */
    MenuLook look() {
        return game.ui().choosingSlotToSave ? MenuLook.TERMINAL : MenuLook.CLASSIC;
    }

    @Override
    public void draw(Graphics2D g2) {
        int width = game.dimensions().screenWidth();
        MenuLook look = look();
        look.background(g2, width, game.dimensions().screenHeight());
        String title = look.prompt(game.ui().choosingSlotToSave ? GameText.SAVE_TITLE.text() : GameText.LOAD_TITLE
                .text());
        g2.setColor(look.text());
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, TITLE_FONT_SIZE));
        g2.drawString(title, UiDraw.centeredX(g2, title, width), TITLE_Y);

        for (SlotSummary slot : game.ui().slots) {
            int y = FIRST_ROW_Y + (slot.slot() - 1) * (ROW_HEIGHT + ROW_GAP);
            drawSlot(g2, slot, new Rectangle(SIDE_MARGIN, y, width - SIDE_MARGIN * 2, ROW_HEIGHT));
        }

        g2.setColor(look.text());
        g2.setFont(g2.getFont().deriveFont(Font.PLAIN, NAME_FONT_SIZE));
        Point back = new Point(UiDraw.centeredX(g2, GameText.BACK.text(), width), BACK_Y);
        CURSOR.option(g2, GameText.BACK.text(), back, game.ui().selectedOption == SlotsInputUseCase.BACK);
        game.ui().addOptionArea(SlotsInputUseCase.BACK, UiDraw.textArea(g2, GameText.BACK.text(), back, CURSOR_OFFSET));
    }

    // The whole window is the option: pointing anywhere on it selects the slot
    private void drawSlot(Graphics2D g2, SlotSummary slot, Rectangle frame) {
        int option = slot.slot() - 1;
        look().window(g2, frame);
        g2.setColor(look().text());
        if (game.ui().selectedOption == option) {
            g2.setFont(g2.getFont().deriveFont(Font.BOLD, NAME_FONT_SIZE));
            g2.drawString(">", frame.x - CURSOR_OFFSET, frame.y + frame.height / 2 + PADDING);
        }
        game.ui().addOptionArea(option, new Box(frame.x, frame.y, frame.width, frame.height));

        Rectangle picture = new Rectangle(frame.x + PADDING, frame.y + PADDING, ThumbnailFiles.WIDTH,
                ThumbnailFiles.HEIGHT);
        drawPicture(g2, slot, picture);
        drawTexts(g2, slot, new Point(picture.x + picture.width + TEXT_GAP, frame.y + PADDING));
    }

    private void drawPicture(Graphics2D g2, SlotSummary slot, Rectangle area) {
        Optional<BufferedImage> picture = slot.canLoad() ? thumbnails.picture(slot.slot()) : Optional.empty();
        if (picture.isPresent()) {
            g2.drawImage(picture.get(), area.x, area.y, area.width, area.height, null);
        } else {
            g2.setColor(look().noPicture());
            g2.fillRect(area.x, area.y, area.width, area.height);
        }
        g2.setColor(look().text());
        g2.drawRect(area.x, area.y, area.width, area.height);
    }

    // Name, then when it was saved, then time, level and map; faded if it cannot be chosen
    private void drawTexts(Graphics2D g2, SlotSummary slot, Point at) {
        MenuLook look = look();
        boolean usable = game.ui().choosingSlotToSave || slot.canLoad();
        g2.setColor(usable ? look.text() : look.faded());
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, NAME_FONT_SIZE));
        int y = at.y + LINE_HEIGHT;
        g2.drawString(GameText.SLOT_NAME.formatted(slot.slot()), at.x, y);

        g2.setFont(g2.getFont().deriveFont(Font.PLAIN, DETAILS_FONT_SIZE));
        y += LINE_HEIGHT;
        switch (slot.status()) {
            case FREE -> g2.drawString(GameText.SLOT_EMPTY.text(), at.x, y);
            case DAMAGED -> {
                g2.setColor(look.alert());
                g2.drawString(GameText.SLOT_DAMAGED.text(), at.x, y);
            }
            case SAVED -> {
                g2.setColor(look.detail());
                g2.drawString(date(slot.savedAt()), at.x, y);
                g2.drawString(GameText.SLOT_DETAILS.formatted(PlayTimeUseCase.format(slot.playSeconds()), slot.level(),
                        GameText.mapName(slot.map())), at.x, y + LINE_HEIGHT);
            }
        }
        g2.setColor(look.text());
    }

    // "2026-12-12T18:39:49.73" is shown as "12/12/2026 18:39"; an unexpected text is shown as it is
    private static String date(String savedAt) {
        try {
            return LocalDateTime.parse(savedAt).format(DATE);
        } catch (DateTimeParseException e) {
            return savedAt;
        }
    }
}
