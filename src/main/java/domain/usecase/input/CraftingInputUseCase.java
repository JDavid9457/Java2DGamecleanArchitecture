package domain.usecase.input;

import java.util.List;
import java.util.Objects;

import domain.model.craft.Recipe;
import domain.model.game.GameAction;
import domain.model.game.GameState;
import domain.model.game.PointerEvent;
import domain.usecase.craft.CraftingUseCase;

/**
 * The bench where things are made: up and down choose what, and Enter makes it. Esc leaves. With the mouse,
 * a click on something makes it.
 */
public class CraftingInputUseCase extends StateInputUseCase {

    private final CraftingUseCase craftingUseCase;

    /**
     * @param desk            menus and sounds, not null
     * @param craftingUseCase what it changes, not null
     */
    public CraftingInputUseCase(MenuDeskUseCase desk, CraftingUseCase craftingUseCase) {
        super(desk);
        this.craftingUseCase = Objects.requireNonNull(craftingUseCase, "crafting");
    }

    /** @param ui the UI state to change, not null */
    public static void open(UiStateUseCase ui) {
        ui.changeState(GameState.CRAFTING);
        ui.selectedOption = 0;
    }

    @Override
    public void handle(GameAction action) {
        switch (action) {
            case MENU -> ui.changeState(GameState.PLAY);
            case CONFIRM -> make();
            default -> moveMenuCursor(action, craftingUseCase.recipes().size() - 1, true);
        }
    }

    @Override
    public void handlePointer(PointerEvent event) {
        if (pointAtOption(event, true)) {
            make();
        }
    }

    private void make() {
        List<Recipe> recipes = craftingUseCase.recipes();
        if (ui.selectedOption < recipes.size()) {
            craftingUseCase.make(recipes.get(ui.selectedOption));
        }
    }
}
