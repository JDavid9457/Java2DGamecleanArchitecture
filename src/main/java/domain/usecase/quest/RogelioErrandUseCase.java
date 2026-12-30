package domain.usecase.quest;

import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.errand.gateway.Errand;
import domain.model.game.SoundId;
import domain.model.quest.QuestStep;
import domain.model.text.StoryText;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.AxeUseCase;
import domain.usecase.item.FlashlightUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.item.MedkitUseCase;
import domain.usecase.item.NormalSwordUseCase;
import domain.usecase.item.PhoneUseCase;
import domain.usecase.item.PickaxeUseCase;
import domain.usecase.item.RedPotionUseCase;
import domain.usecase.item.WoodShieldUseCase;

/** Don Rogelio: he explains what happened, asks for favours and pays them with tools. */
public class RogelioErrandUseCase implements Errand {

    private final Surroundings game;

    /** @param game the place, not null */
    public RogelioErrandUseCase(Surroundings game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    @Override
    public Optional<String> talk() {
        return new VegaStartUseCase(game).isAwake() ? Optional.of(StoryText.ROGELIO_VEGA_AWAKE.text())
                : game.quests().step().map(this::answer);
    }

    private String answer(QuestStep step) {
        return switch (step) {
            case WAKE_UP -> goOn(StoryText.WELCOME.text());
            case FILL_CANTEEN -> StoryText.WATER_REMINDER.text();
            case BRING_WATER -> thankForWater();
            case SALVAGE_WIRE -> forSupplies(step, StoryText.WIRE_REMINDER.text(), StoryText.WIRE_THANKS.text());
            case CHOP_WOOD -> forSupplies(step, StoryText.WOOD_REMINDER.text(), StoryText.WOOD_THANKS.text());
            case MINE_CONDUCTORS -> forSupplies(step, StoryText.MINE_REMINDER.text(), StoryText.MINE_THANKS.text());
            case HACK_ROBOT -> StoryText.ROBOT_REMINDER.text();
            case ASSESS_DATA_CENTER -> StoryText.DATA_CENTER_REMINDER.text();
            case TELL_ROGELIO, COMPLETE -> goOn(StoryText.PANELS_PLAN.text());
            case TAKE_GUN -> StoryText.GUN_REMINDER.text();
            case TAKE_PANEL -> lookAtPanel();
            case CARRY_PANEL, REACH_VEGA, UNLOCK_LAB, LEAVE_LAB, CONNECT_PANEL -> StoryText.CARRY_REMINDER.text();
            case CHECK_VEGA, UNPLUG_COFFEE, WAKE_VEGA, INSTALL_TRANSLATOR, MEET_ANIMALS, REPORT_VEGA ->
                    StoryText.VEGA_REMINDER.text();
            case CATCH_THIEF -> StoryText.THIEF_REMINDER.text();
        };
    }

    private String goOn(String words) {
        game.quests().advance();
        game.events().playSound(SoundId.POWER_UP);
        return words;
    }

    private String thankForWater() {
        NormalSwordUseCase sword = new NormalSwordUseCase(game.events());
        WoodShieldUseCase shield = new WoodShieldUseCase(game.events());
        give(sword);
        give(shield);
        game.player().equip(sword);
        game.player().equip(shield);
        new WireTrailUseCase(game).scatter();
        return goOn(StoryText.WATER_THANKS.text());
    }

    // The panel is for the data center: the player keeps it
    private String lookAtPanel() {
        if (!SuppliesUseCase.areReady(QuestStep.TAKE_PANEL, game.player())) {
            return StoryText.PANEL_REMINDER.text();
        }
        give(new MedkitUseCase(game.events()));
        give(new RedPotionUseCase(game.events()));
        return goOn(StoryText.PANEL_THANKS.text());
    }

    private String forSupplies(QuestStep step, String reminder, String thanks) {
        PlayerUseCase playerUseCase = game.player();
        if (!SuppliesUseCase.areReady(step, playerUseCase)) {
            if (step == QuestStep.SALVAGE_WIRE) {
                new WireTrailUseCase(game).scatter();
            }
            return reminder;
        }
        SuppliesUseCase.of(step).forEach(supply -> supply.takeFrom(playerUseCase));
        rewardOf(step).forEach(this::give);
        return goOn(thanks);
    }

    private Stream<ItemUseCase> rewardOf(QuestStep step) {
        return switch (step) {
            case SALVAGE_WIRE -> Stream.of(new AxeUseCase(game.events()));
            case CHOP_WOOD -> Stream.of(new PickaxeUseCase(game.events()), new FlashlightUseCase(game.events()),
                    new RedPotionUseCase(game.events()));
            case MINE_CONDUCTORS -> Stream.of(new PhoneUseCase(game.events()), new RedPotionUseCase(game.events()),
                    new RedPotionUseCase(game.events()));
            default -> Stream.empty();
        };
    }

    private void give(ItemUseCase itemUseCase) {
        new GiftsUseCase(game).give(itemUseCase);
    }
}
