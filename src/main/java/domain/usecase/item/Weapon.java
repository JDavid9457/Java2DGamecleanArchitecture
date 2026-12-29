package domain.usecase.item;

import java.util.Optional;

import domain.model.character.Edge;
import domain.model.game.Material;
import domain.model.game.SoundId;
import domain.model.gateways.GameEvents;
import domain.model.geometry.Box;

/** Held in the weapon hand. Selecting it in the inventory equips it. */
public abstract class Weapon extends Item {

    /** How many times a weapon can be improved. */
    public static final int MOST_UPGRADES = 3;

    // What each upgrade adds to its price
    private static final int UPGRADE_WORTH = 120;

    private final int attackValue;
    private final String attackSprites;
    private final Box attackArea;
    private final int knockBackPower;
    private int upgrades;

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
        return attackValue + upgrades;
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

    /** @return how many times it has been improved: 0..{@link #MOST_UPGRADES} */
    public final int upgrades() {
        return upgrades;
    }

    /**
     * @param times how many times it has been improved; kept within 0..{@link #MOST_UPGRADES}
     */
    public final void setUpgrades(int times) {
        upgrades = Math.clamp(times, 0, MOST_UPGRADES);
    }

    /** @return false if there is nothing to swing: empty hands */
    public boolean canFight() {
        return true;
    }

    /** @return false if it cannot get any better */
    public final boolean canImprove() {
        return canFight() && upgrades < MOST_UPGRADES;
    }

    @Override
    public final String mark() {
        return upgrades == 0 ? "" : "+" + upgrades;
    }

    @Override
    public int price() {
        return super.price() + upgrades * UPGRADE_WORTH;
    }

    @Override
    public void useFromInventory(ItemUser user) {
        user.equip(this);
    }
}
