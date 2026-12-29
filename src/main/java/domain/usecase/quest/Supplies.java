package domain.usecase.quest;

import java.util.List;
import java.util.stream.Collectors;

import domain.model.game.Ammo;
import domain.model.game.ItemId;
import domain.model.quest.QuestStep;
import domain.usecase.entity.Player;
import domain.usecase.text.StoryText;

/** What has to be brought in each step of the story. */
final class Supplies {

    static final int WIRES = 3;
    static final int WOOD = 5;
    static final int STONES = 10;
    static final int PANELS = 1;

    private Supplies() {
    }

    /** @return what that step asks for; empty if it asks for nothing */
    static List<Supply> of(QuestStep step) {
        return switch (step) {
            case SALVAGE_WIRE -> List.of(Supply.of(ItemId.COPPER_WIRE, StoryText.COPPER_WIRE, WIRES));
            case CHOP_WOOD -> List.of(Supply.of(ItemId.WOOD, StoryText.WOOD, WOOD));
            case MINE_CONDUCTORS -> List.of(Supply.of(Ammo.STONE, StoryText.STONES, STONES),
                    Supply.of(ItemId.GOLD_NUGGET, StoryText.GOLD, 1));
            case TAKE_PANEL -> List.of(Supply.of(ItemId.SOLAR_PANEL, StoryText.SOLAR_PANEL, PANELS));
            default -> List.of();
        };
    }

    /** @return true if that step asks for something and the player carries it all */
    static boolean areReady(QuestStep step, Player player) {
        List<Supply> wanted = of(step);
        return !wanted.isEmpty() && wanted.stream().allMatch(supply -> supply.isEnough(player));
    }

    /** @return "Stones 4/10, Gold 0/1"; empty if that step asks for nothing */
    static String progress(QuestStep step, Player player) {
        return of(step).stream().map(supply -> supply.progress(player)).collect(Collectors.joining(", "));
    }
}
