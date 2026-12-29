package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GameState;
import domain.model.game.GridSize;
import domain.model.game.PointerEvent;
import domain.model.geometry.Box;
import domain.model.text.Language;
import domain.model.text.Phrasebook;
import domain.usecase.input.InputDispatcher;
import domain.usecase.input.MenuArea;
import domain.usecase.input.OptionsInput;
import domain.usecase.input.UiState;
import domain.usecase.item.Item;
import domain.usecase.item.Pistol;
import domain.usecase.ports.GamePorts;
import domain.usecase.ports.SettingsPorts;
import domain.usecase.text.GameText;
import domain.usecase.villager.Neighbour;
import domain.usecase.villager.Villager;
import infrastructure.drivenadapters.text.ResourceTextRepository;

/** The language is changed in Options, at once and for the next time. */
class LanguageMenuTest {

    private final FakePorts.Settings saved = new FakePorts.Settings();
    private final FakePorts.Display display = new FakePorts.Display();
    private final FakePorts.Input keys = new FakePorts.Input();
    private final FakePorts.Events events = new FakePorts.Events();
    private final GameContext game = GameContext.create(new GameDimensions(48, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), FakePorts.storage(), keys,
                    new SettingsPorts(saved, display, new ResourceTextRepository())),
            new UiState(), events);
    private final InputDispatcher dispatcher = new InputDispatcher(game);

    @BeforeEach
    void inTheOptions() {
        OptionsInput.open(game.ui(), GameState.PLAY);
        game.ui().selectedOption = OptionsInput.LANGUAGE_ROW;
    }

    @AfterEach
    void backToEnglish() {
        Phrasebook.use(new ResourceTextRepository().load(Language.ENGLISH));
    }

    private void press(GameAction action) {
        keys.pressed.add(action);
        dispatcher.processPendingInput();
    }

    @Test
    void theArrowsAndEnterChangeItAndItIsSaved() {
        press(GameAction.RIGHT);
        assertEquals(Language.SPANISH, game.settings().language());
        assertEquals(Language.SPANISH, saved.load().language());
        assertEquals("Opciones", GameText.OPTIONS.text());
        assertEquals(GameText.WINDOW_TITLE.text(), display.title);

        press(GameAction.LEFT);
        assertEquals("Options", GameText.OPTIONS.text());
        press(GameAction.CONFIRM);
        assertEquals("Opciones", GameText.OPTIONS.text());
        assertEquals(OptionsInput.LANGUAGE_ROW, game.ui().selectedOption);
    }

    @Test
    void theMouseChangesItToo() {
        game.ui().addMenuArea(MenuArea.step(OptionsInput.LANGUAGE_ROW, new Box(100, 100, 20, 20), 1));
        keys.pointer.add(new PointerEvent(PointerEvent.Type.CLICK, 110, 110));
        dispatcher.processPendingInput();
        assertEquals(Language.SPANISH, game.settings().language());
    }

    // What was already in the game when it changed: nothing keeps its old name
    @Test
    void whatAlreadyExistsChangesItsWords() {
        Item pistol = new Pistol(events);
        Villager nico = new Villager(game, Neighbour.NICO);
        assertEquals("Pistol", pistol.name());

        press(GameAction.RIGHT);

        assertEquals("Pistola", pistol.name());
        assertTrue(pistol.description().startsWith("[Pistola]\nUn disparo"), pistol.description());
        nico.speak();
        assertEquals(GameText.NICO_DIALOGUES.lines().get(0), events.dialogues.getLast());
        assertTrue(events.dialogues.getLast().contains("robot"));
    }

    @Test
    void theSavedLanguageIsUsedFromTheStart() {
        game.settings().changeLanguage(1);
        Phrasebook.use(new ResourceTextRepository().load(Language.ENGLISH));

        game.settings().load();

        assertEquals("Opciones", GameText.OPTIONS.text());
    }
}
