package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.gateways.GameEvents;
import domain.usecase.text.GameText;
import domain.usecase.text.StoryText;

/** One of the panels of the plane: a quarter of what the data center needs. Nobody pays anything for it. */
public class SolarPanel extends Item {

    public SolarPanel(GameEvents events) {
        super(events);
        name = StoryText.SOLAR_PANEL;
        description = GameText.itemDescription(name, StoryText.SOLAR_PANEL_DESCRIPTION);
        image = Sprite.tile("objects/solar_panel");
    }

    @Override
    public ItemId id() {
        return ItemId.SOLAR_PANEL;
    }
}
