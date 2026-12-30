package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;
import domain.model.text.StoryText;

/** One of the panels of the plane: a quarter of what the data center needs. Nobody pays anything for it. */
public class SolarPanelUseCase extends ItemUseCase {

    public SolarPanelUseCase(GameEvents events) {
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
