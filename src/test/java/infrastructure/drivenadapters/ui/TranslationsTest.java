package infrastructure.drivenadapters.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import domain.model.character.BodyPart;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.ItemId;
import domain.model.hack.HackOrder;
import domain.model.quest.QuestStep;
import domain.model.text.GameText;
import domain.model.text.Language;
import domain.model.text.Phrasebook;
import domain.model.text.StoryText;
import domain.model.text.gateway.WordingRepository;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.item.ItemCatalogUseCase;
import domain.usecase.item.ItemUseCase;
import infrastructure.drivenadapters.render.SpriteRepository;
import infrastructure.drivenadapters.text.ResourceTextRepository;

/** Every language has every text, with the same blanks to fill, and they fit where they are read. */
class TranslationsTest {

    // What is read in the dialogue box, by the end of its name or one by one
    private static final Pattern DIALOGUE = Pattern
            .compile(".*(_DIALOGUES|_AWAKE|_ASKS|_HINT|_REMINDER|_ASKED|_THANKS|_GREETING)");
    private static final Set<WordingRepository> MORE_DIALOGUES = Set.of(GameText.VEGA_SCREEN, GameText.LEVEL_UP,
            GameText.HASTE_DRUNK, GameText.POTION_DRUNK, GameText.LIFE_ALREADY_FULL, GameText.FELL_INTO_PIT,
            GameText.HEALING_POOL, GameText.FOOD_EATEN, GameText.NOT_HUNGRY, GameText.TRUCK_FIXED,
            GameText.BOTTLE_SOLD, GameText.COME_AGAIN,
            GameText.MEDKIT_USED, GameText.LIFE_ALREADY_FULL_MEDKIT, GameText.SAVE_FAILED, GameText.TRUCK_HINT,
            StoryText.WELCOME, StoryText.CANTEEN_FULL, StoryText.PANELS_PLAN, StoryText.PANEL_GUARDED,
            StoryText.PANEL_NO_ROOM, StoryText.PANEL_TAKEN, StoryText.ASSESSMENT,
            StoryText.LAB_LANDING, StoryText.LAB_UNLOCKED, StoryText.LAB_DOOR_OPEN, StoryText.PANEL_RACK_ONE,
            StoryText.PANEL_CONNECTED, StoryText.COFFEE_UNPLUGGED, StoryText.COFFEE_MACHINE_OFF,
            StoryText.VEGA_NO_POWER,
            StoryText.VEGA_STILL_NO_POWER, StoryText.VEGA_WAKES, StoryText.VEGA_CHAT, StoryText.VEGA_TRANSLATOR,
            StoryText.VEGA_COLLARS, StoryText.VEGA_FAREWELL);
    private static final int DIALOGUE_LINES = 4;
    private static final int DIALOGUE_ROOM = 612;
    private static final float DIALOGUE_FONT = 32f;
    private static final Pattern BLANK = Pattern.compile("%[0-9]*[a-zA-Z%]");

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private Graphics2D g2;

    @BeforeEach
    void gameFont() throws Exception {
        g2 = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB).createGraphics();
        try (InputStream font = getClass().getResourceAsStream("/res/font/x12y16pxMaruMonica.ttf")) {
            g2.setFont(Font.createFont(Font.TRUETYPE_FONT, font));
        }
    }

    @AfterEach
    void backToEnglish() {
        speak(Language.ENGLISH);
    }

    private static void speak(Language language) {
        Phrasebook.use(new ResourceTextRepository().load(language));
    }

    private static List<WordingRepository> everyText() {
        return Stream.concat(Stream.of(GameText.values()), Stream.of(StoryText.values())).map(WordingRepository.class::cast)
                .toList();
    }

    private static Properties file(Language language) throws Exception {
        Properties texts = new Properties();
        try (InputStream stream = TranslationsTest.class.getResourceAsStream("/res/text/" + language.code()
                + ".properties")) {
            texts.load(new InputStreamReader(stream, StandardCharsets.UTF_8));
        }
        return texts;
    }

    private static List<String> blanks(String text) {
        return BLANK.matcher(text).results().map(MatchResult::group).toList();
    }

    @ParameterizedTest
    @EnumSource(Language.class)
    void itsFileHasTheWordsOfEveryTextAndNoOther(Language language) throws Exception {
        Set<String> written = file(language).stringPropertyNames().stream().map(key -> key.split("\\.")[0])
                .collect(Collectors.toCollection(TreeSet::new));
        Set<String> needed = everyText().stream().map(WordingRepository::name).collect(Collectors.toCollection(TreeSet::new));

        assertEquals(needed, written);
        assertEquals(everyText().size(), needed.size(), "two texts with the same name");
        file(language).forEach((key, words) -> assertTrue(!words.toString().isBlank(), key + " is empty"));
    }

    @ParameterizedTest
    @EnumSource(Language.class)
    void theBlanksAreTheSameAsInEnglish(Language language) {
        List<List<String>> english = everyText().stream().map(text -> blanks(text.text())).toList();
        speak(language);
        for (int i = 0; i < english.size(); i++) {
            assertEquals(english.get(i), blanks(everyText().get(i).text()), everyText().get(i).name());
        }
    }

    @ParameterizedTest
    @EnumSource(Language.class)
    void whatIsSaidFitsInTheDialogueBox(Language language) {
        speak(language);
        g2.setFont(g2.getFont().deriveFont(DIALOGUE_FONT));
        everyText().stream().filter(text -> DIALOGUE.matcher(text.name()).matches() || MORE_DIALOGUES.contains(text))
                .forEach(text -> text.lines().forEach(page -> assertFits(text.name(), page)));
    }

    private void assertFits(String name, String page) {
        assertTrue(page.lines().count() <= DIALOGUE_LINES, name + " has too many lines: " + page);
        page.replace("%d", "10").replace("%s", GameText.MACHINE_GUN.text()).lines().forEach(line -> {
            int width = g2.getFontMetrics().stringWidth(line.strip());
            assertTrue(width <= DIALOGUE_ROOM, name + " is " + width + " wide: " + line);
        });
    }

    @ParameterizedTest
    @EnumSource(Language.class)
    void theDescriptionsFitInTheirBox(Language language) {
        speak(language);
        InventoryPanel panel = new InventoryPanel(game, new SpriteRepository(48));
        ItemCatalogUseCase catalog = new ItemCatalogUseCase(game.events());
        for (ItemId id : ItemId.values()) {
            ItemUseCase itemUseCase = catalog.create(id);
            assertTrue(panel.descriptionFits(g2, itemUseCase.description()), id + ": " + itemUseCase.description());
        }
    }

    @ParameterizedTest
    @EnumSource(Language.class)
    void thePasswordsHaveFivePlainLettersAndEachIsDifferent(Language language) {
        speak(language);
        List<String> words = GameText.PASSWORDS.lines();
        words.forEach(word -> assertTrue(word.matches("[A-Z]{5}"), word));
        assertEquals(words.size(), Set.copyOf(words).size());
    }

    @ParameterizedTest
    @EnumSource(Language.class)
    void everyControlSaysItsKey(Language language) {
        speak(language);
        assertEquals(12, GameText.CONTROLS.lines().size());
        GameText.CONTROLS.lines().forEach(row -> assertEquals(2, row.split(" \\| ").length, row));
    }

    @Test
    void whatDependsOnTheGameAlwaysHasWords() {
        Stream.of(HackOrder.values()).forEach(order -> assertHasWords(GameText.orderName(order)));
        Stream.of(BodyPart.values()).forEach(part -> assertHasWords(GameText.zombieLost(part)));
        Stream.of(QuestStep.values()).filter(step -> step != QuestStep.COMPLETE)
                .forEach(step -> assertTrue(!StoryText.objective(step).isBlank()));
    }

    private static void assertHasWords(WordingRepository text) {
        assertTrue(!text.text().equals(text.name()), text.name());
    }
}
