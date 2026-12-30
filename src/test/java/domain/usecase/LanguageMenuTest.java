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
import domain.model.menu.MenuArea;
import domain.model.ports.GamePorts;
import domain.model.ports.SettingsPorts;
import domain.model.text.GameText;
import domain.model.text.Language;
import domain.model.text.Phrasebook;
import domain.model.villager.Neighbour;
import domain.usecase.input.InputDispatcherUseCase;
import domain.usecase.input.OptionsInputUseCase;
import domain.usecase.input.UiStateUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.item.PistolUseCase;
import domain.usecase.villager.VillagerUseCase;
import infrastructure.drivenadapters.text.ResourceTextRepository;

/** The language is changed in Options, at once and for the next time. */
class LanguageMenuTest {

    private final FakePorts.Settings saved = new FakePorts.Settings();
    private final FakePorts.Display display = new FakePorts.Display();
    private final FakePorts.Input keys = new FakePorts.Input();
    private final FakePorts.Events events = new FakePorts.Events();
    private final GameContextUseCase game = GameContextUseCase.create(new GameDimensions(48, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), FakePorts.storage(), keys,
                    new SettingsPorts(saved, display, new ResourceTextRepository())),
            new UiStateUseCase(), events);
    private final InputDispatcherUseCase dispatcher = new InputDispatcherUseCase(game);

    @BeforeEach
    void inTheOptions() {
        OptionsInputUseCase.open(game.ui(), GameState.PLAY);
        game.ui().selectedOption = OptionsInputUseCase.LANGUAGE_ROW;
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
        assertEquals(OptionsInputUseCase.LANGUAGE_ROW, game.ui().selectedOption);
    }

    @Test
    void theMouseChangesItToo() {
        game.ui().addMenuArea(MenuArea.step(OptionsInputUseCase.LANGUAGE_ROW, new Box(100, 100, 20, 20), 1));
        keys.pointer.add(new PointerEvent(PointerEvent.Type.CLICK, 110, 110));
        dispatcher.processPendingInput();
        assertEquals(Language.SPANISH, game.settings().language());
    }

    // What was already in the game when it changed: nothing keeps its old name
    @Test
    void whatAlreadyExistsChangesItsWords() {
        ItemUseCase pistol = new PistolUseCase(events);
        VillagerUseCase nico = new VillagerUseCase(game, Neighbour.NICO);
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
