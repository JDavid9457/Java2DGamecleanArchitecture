package domain.usecase.quest;

import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import domain.model.errand.Errand;
import domain.model.game.SoundId;
import domain.model.quest.QuestStep;
import domain.usecase.entity.Player;
import domain.usecase.entity.Surroundings;
import domain.usecase.item.Axe;
import domain.usecase.item.Flashlight;
import domain.usecase.item.Item;
import domain.usecase.item.ItemBag;
import domain.usecase.item.Medkit;
import domain.usecase.item.NormalSword;
import domain.usecase.item.Phone;
import domain.usecase.item.Pickaxe;
import domain.usecase.item.RedPotion;
import domain.usecase.item.WoodShield;
import domain.usecase.text.StoryText;

/** Don Rogelio: he explains what happened, asks for favours and pays them with tools. */
public class RogelioErrand implements Errand {

    private final Surroundings game;

    /** @param game the place, not null */
    public RogelioErrand(Surroundings game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    @Override
    public Optional<String> talk() {
        return new VegaStart(game).isAwake() ? Optional.of(StoryText.ROGELIO_VEGA_AWAKE.text())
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
            case CHECK_VEGA, UNPLUG_COFFEE, WAKE_VEGA -> StoryText.VEGA_REMINDER.text();
            case CATCH_THIEF -> StoryText.THIEF_REMINDER.text();
        };
    }

    private String goOn(String words) {
        game.quests().advance();
        game.events().playSound(SoundId.POWER_UP);
        return words;
    }

    private String thankForWater() {
        NormalSword sword = new NormalSword(game.events());
        WoodShield shield = new WoodShield(game.events());
        give(sword);
        give(shield);
        game.player().equip(sword);
        game.player().equip(shield);
        new WireTrail(game).scatter();
        return goOn(StoryText.WATER_THANKS.text());
    }

    // The panel is for the data center: the player keeps it
    private String lookAtPanel() {
        if (!Supplies.areReady(QuestStep.TAKE_PANEL, game.player())) {
            return StoryText.PANEL_REMINDER.text();
        }
        give(new Medkit(game.events()));
        give(new RedPotion(game.events()));
        return goOn(StoryText.PANEL_THANKS.text());
    }

    private String forSupplies(QuestStep step, String reminder, String thanks) {
        Player player = game.player();
        if (!Supplies.areReady(step, player)) {
            if (step == QuestStep.SALVAGE_WIRE) {
                new WireTrail(game).scatter();
            }
            return reminder;
        }
        Supplies.of(step).forEach(supply -> supply.takeFrom(player));
        rewardOf(step).forEach(this::give);
        return goOn(thanks);
    }

    private Stream<Item> rewardOf(QuestStep step) {
        return switch (step) {
            case SALVAGE_WIRE -> Stream.of(new Axe(game.events()));
            case CHOP_WOOD -> Stream.of(new Pickaxe(game.events()), new Flashlight(game.events()),
                    new RedPotion(game.events()));
            case MINE_CONDUCTORS -> Stream.of(new Phone(game.events()), new RedPotion(game.events()),
                    new RedPotion(game.events()));
            default -> Stream.empty();
        };
    }

    // With a full bag, it is left at the player's feet
    private void give(Item item) {
        Player player = game.player();
        if (ItemBag.hasRoomFor(player.inventory(), item)) {
            ItemBag.store(player.inventory(), item);
        } else {
            item.moveTo(player.worldX(), player.worldY());
            game.world().addObject(game.world().currentMap(), item);
        }
    }
}
