package domain.usecase.input;

import java.util.Objects;

import domain.model.exceptions.BusinessException;
import domain.model.game.GameAction;
import domain.model.game.GameState;
import domain.model.game.PointerEvent;
import domain.model.game.SoundId;
import domain.model.game.gateway.GameEvents;
import domain.model.menu.MenuArea;
import domain.model.text.GameText;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.WeaponUseCase;

/**
 * Character screen: stats plus inventory. Enter, or a click on the selected
 * item, equips or uses it; X opens the workshop; G leaves it on the floor; C
 * or Esc closes it.
 */
public class CharacterInputUseCase extends StateInputUseCase {

    private final PlayerUseCase playerUseCase;
    private final GameEvents events;

    public CharacterInputUseCase(MenuDeskUseCase desk, PlayerUseCase playerUseCase, GameEvents events) {
        super(desk);
        this.playerUseCase = Objects.requireNonNull(playerUseCase, "player");
        this.events = Objects.requireNonNull(events, "events");
    }

    @Override
    public void handle(GameAction action) {
        switch (action) {
            case CHARACTER, MENU -> ui.changeState(GameState.PLAY);
            case CONFIRM -> useSelectedItem();
            case CHANGE_ROUNDS -> openWorkshop();
            case THROW -> playerUseCase.belongings().dropFromBag(selectedItem());
            default -> movePlayerSlot(action);
        }
    }

    // The first click selects a slot; another one on it uses what it holds
    @Override
    public void handlePointer(PointerEvent event) {
        clickedArea(event, MenuArea.Kind.OPTION).ifPresent(slot -> {
            if (slot.option() == selectedItem()) {
                useSelectedItem();
            } else {
                ui.playerSlotCol = slot.option() % UiStateUseCase.INVENTORY_COLUMNS;
                ui.playerSlotRow = slot.option() / UiStateUseCase.INVENTORY_COLUMNS;
                audio.playSoundEffect(SoundId.CURSOR);
            }
        });
    }

    // On the weapon under the cursor, or else on the one in hand
    private void openWorkshop() {
        boolean onWeapon = playerUseCase.inventory().hasItemAt(selectedItem())
                && playerUseCase.inventory().get(selectedItem()) instanceof WeaponUseCase;
        playerUseCase.openWorkshop(onWeapon ? playerUseCase.inventory().get(selectedItem()) : playerUseCase.weapon());
    }

    private int selectedItem() {
        return UiStateUseCase.itemIndexOnSlot(ui.playerSlotCol, ui.playerSlotRow);
    }

    private void useSelectedItem() {
        try {
            playerUseCase.belongings().selectItem(selectedItem());
        } catch (BusinessException e) {
            // Items with no use (a key...): tell the player, nothing else happens
            events.showMessage(GameText.problem(e.error()).text());
        }
    }
}
