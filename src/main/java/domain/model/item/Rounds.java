package domain.model.item;

import domain.model.game.Ammo;
import domain.model.game.ItemId;
import domain.model.text.GameText;
import domain.model.text.gateway.PhraseRepository;

/** What the boxes of shells and of special bullets hold: a new kind is one line here. */
public enum Rounds {
    SHELLS(ItemId.SHELLS, Ammo.SHELL, new Lot("objects/shells", 12, 30),
            GameText.SHELLS, GameText.SHELLS_DESCRIPTION),
    HOLLOW_POINT(ItemId.HOLLOW_ROUNDS, Ammo.HOLLOW_POINT, new Lot("objects/rounds_hollow", 15, 45),
            GameText.HOLLOW_ROUNDS, GameText.HOLLOW_ROUNDS_DESCRIPTION),
    INCENDIARY(ItemId.FIRE_ROUNDS, Ammo.INCENDIARY, new Lot("objects/rounds_fire", 10, 60),
            GameText.FIRE_ROUNDS, GameText.FIRE_ROUNDS_DESCRIPTION),
    EXPLOSIVE(ItemId.BLAST_ROUNDS, Ammo.EXPLOSIVE, new Lot("objects/rounds_blast", 6, 90),
            GameText.BLAST_ROUNDS, GameText.BLAST_ROUNDS_DESCRIPTION),
    SHOCK(ItemId.SHOCK_ROUNDS, Ammo.SHOCK, new Lot("objects/rounds_shock", 10, 55),
            GameText.SHOCK_ROUNDS, GameText.SHOCK_ROUNDS_DESCRIPTION);

    /** The picture of a box, how many rounds it holds and what it costs. */
    public record Lot(String image, int units, int price) {
    }

    private final ItemId id;
    private final Ammo ammo;
    private final Lot lot;
    private final PhraseRepository displayName;
    private final PhraseRepository description;

    Rounds(ItemId id, Ammo ammo, Lot lot, PhraseRepository displayName, PhraseRepository description) {
        this.id = id;
        this.ammo = ammo;
        this.lot = lot;
        this.displayName = displayName;
        this.description = description;
    }

    public ItemId id() {
        return id;
    }

    public Ammo ammo() {
        return ammo;
    }

    public Lot lot() {
        return lot;
    }

    public PhraseRepository displayName() {
        return displayName;
    }

    public PhraseRepository description() {
        return description;
    }
}
