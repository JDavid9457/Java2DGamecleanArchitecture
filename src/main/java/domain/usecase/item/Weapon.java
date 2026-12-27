package domain.usecase.item;

import java.util.Optional;

import domain.model.character.Edge;
import domain.model.game.Material;
import domain.model.game.SoundId;
import domain.model.gateways.GameEvents;
import domain.model.geometry.Box;

/** Held in the weapon hand. Selecting it in the inventory equips it. */
public abstract class Weapon extends Item {

    private final int attackValue;
    private final String attackSprites;
    private final Box attackArea;
    private final int knockBackPower;

    /**
     * @param events    the game
     * @param stats         attack value, reach in pixels and knock back power
     * @param attackSprites base name of the player's swing images with this weapon
     */
    protected Weapon(GameEvents events, WeaponStats stats, String attackSprites) {
        super(events);
        this.attackValue = stats.attackValue();
        this.attackSprites = attackSprites;
        this.attackArea = new Box(0, 0, stats.reach(), stats.reach());
        this.knockBackPower = stats.knockBackPower();
    }

    /** @return how far it reaches in front of whoever holds it */
    public Box attackArea() {
        return attackArea;
    }

    /** @return how far a hit pushes a monster back, &gt;= 0 */
    public int knockBackPower() {
        return knockBackPower;
    }

    /** Multiplied by the player's strength to get the attack. */
    public int attackValue() {
        return attackValue;
    }

    /** Base name of the swing images, for example "player/boy_attack". */
    public String attackSprites() {
        return attackSprites;
    }

    /**
     * How well it breaks things of that material: each hit counts as this
     * many. 0 means it does not break it at all (a sword does not cut trees).
     *
     * @param material not null
     * @return &gt;= 0
     */
    public int powerAgainst(Material material) {
        return 0;
    }

    /** @return the sound of this tool cutting wood */
    public SoundId woodSound() {
        return SoundId.CUT_TREE;
    }

    /** @return how long a swing takes; heavy tools are slower */
    public SwingTiming swingTiming() {
        return SwingTiming.NORMAL;
    }

    /** True if a swing hits what is in front of the player; a gun shoots instead. */
    public boolean hitsUpClose() {
        return true;
    }

    /** @return how well it tears off each part of a body; by default it does not */
    public Edge edge() {
        return Edge.BLUNT;
    }

    /** @return how much slower the player walks with it in hand, in pixels a frame, &gt;= 0 */
    public int slowdown() {
        return 0;
    }

    /** @return its heat, if cutting makes it hot (the chainsaw) */
    public Optional<Overheat> overheat() {
        return Optional.empty();
    }

    /** True if it is too hot to use now. */
    public final boolean isHot() {
        return overheat().map(Overheat::isHot).orElse(false);
    }

    /** True if it can cut trees. */
    public final boolean cutsTrees() {
        return powerAgainst(Material.WOOD) > 0;
    }

    @Override
    public void useFromInventory(ItemUser user) {
        user.equip(this);
    }
}
