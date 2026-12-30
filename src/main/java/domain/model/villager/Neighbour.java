package domain.model.villager;

import domain.model.game.GameMap;
import domain.model.game.TileLocation;
import domain.model.text.GameText;
import domain.model.text.gateway.PhraseRepository;
import domain.model.text.StoryText;
import domain.model.text.gateway.WordingRepository;

/** Who is who in the village and in the fenced town: their name, their pictures, what they say and where they spend the night. */
public enum Neighbour {
    /** The old wizard, in the square. */
    OLD_MAN(GameText.OLD_MAN, "npc/oldman", GameText.OLD_MAN_DIALOGUES,
            new TileLocation(GameMap.HOUSE_OLD_MAN.ordinal(), 4, 5)),
    /** She grows the flowers of the street. */
    ELENA(GameText.ELENA, "npc/elena", GameText.ELENA_DIALOGUES,
            new TileLocation(GameMap.HOUSE_FAMILY.ordinal(), 6, 5)),
    /** Her little brother, who loves robots. */
    NICO(GameText.NICO, "npc/nico", GameText.NICO_DIALOGUES,
            new TileLocation(GameMap.HOUSE_FAMILY.ordinal(), 2, 6)),
    /** He was a soldier. */
    RAMON(GameText.RAMON, "npc/ramon", GameText.RAMON_DIALOGUES,
            new TileLocation(GameMap.HOUSE_WORKSHOP.ordinal(), 5, 5)),
    /** The mother of Elena and Nico, always at home. */
    ANA(GameText.ANA, "npc/ana", GameText.ANA_DIALOGUES,
            new TileLocation(GameMap.HOUSE_FAMILY.ordinal(), 2, 4)),
    /** He makes gadgets in the workshop, out of what he is brought. */
    BRUNO(GameText.BRUNO, "npc/bruno", GameText.BRUNO_DIALOGUES,
            new TileLocation(GameMap.HOUSE_WORKSHOP.ordinal(), 3, 3)),
    /** The mechanic who shares the workshop with Bruno: he knows about robots. */
    EFRAIN(GameText.EFRAIN, "npc/efrain", GameText.EFRAIN_DIALOGUES,
            new TileLocation(GameMap.HOUSE_WORKSHOP.ordinal(), 2, 5)),
    /** The guard of the gate of the fenced town. */
    SAMUEL(GameText.SAMUEL, "npc/samuel", GameText.SAMUEL_DIALOGUES,
            new TileLocation(GameMap.TOWN_COTTAGE.ordinal(), 3, 4)),
    /** She looks after the animals of the town. */
    LUCIA(GameText.LUCIA, "npc/lucia", GameText.LUCIA_DIALOGUES,
            new TileLocation(GameMap.TOWN_FARM.ordinal(), 5, 5)),
    /** Her daughter, who has never been out of the town. */
    SARA(GameText.SARA, "npc/sara", GameText.SARA_DIALOGUES,
            new TileLocation(GameMap.TOWN_FARM.ordinal(), 2, 3)),
    /** The scientist who built the intelligence of the laboratory, and switched it off. */
    IRENE(GameText.IRENE, "npc/irene", GameText.IRENE_DIALOGUES,
            new TileLocation(GameMap.LABORATORY.ordinal(), 4, 6)),
    /** The technician of the servers. */
    TOMAS(GameText.TOMAS, "npc/tomas", GameText.TOMAS_DIALOGUES,
            new TileLocation(GameMap.LABORATORY.ordinal(), 17, 9)),
    /** He took the player in after the crash. He never leaves his refuge. */
    ROGELIO(StoryText.ROGELIO, "npc/rogelio", StoryText.ROGELIO_DIALOGUES,
            new TileLocation(GameMap.ROGELIO_REFUGE.ordinal(), 4, 3));

    private final WordingRepository displayName;
    private final String sprites;
    private final WordingRepository dialogues;
    private final TileLocation home;

    Neighbour(WordingRepository displayName, String sprites, WordingRepository dialogues, TileLocation home) {
        this.displayName = displayName;
        this.sprites = sprites;
        this.dialogues = dialogues;
        this.home = home;
    }

    public PhraseRepository displayName() {
        return displayName;
    }

    /** @return name of their walking pictures, without direction nor number */
    public String sprites() {
        return sprites;
    }

    /** @return what they say, one line each time they are spoken to */
    public WordingRepository dialogues() {
        return dialogues;
    }

    /** @return where they spend the night */
    public TileLocation home() {
        return home;
    }
}
