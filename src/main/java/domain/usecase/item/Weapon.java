package domain.usecase.item;

import domain.model.game.Material;
import domain.model.game.SoundId;
import domain.model.geometry.Box;
import domain.usecase.GameContext;
import domain.usecase.entity.Player;

/** Held in the weapon hand. Selecting it in the inventory equips it. */
public abstract class Weapon extends Item {

    private final int attackValue;
    private final String attackSprites;

    /**
     * @param game     the game
     * @param stats         attack value, reach in pixels and knock back power
     * @param attackSprites base name of the player's swing images with this weapon
     */
    protected Weapon(GameContext game, WeaponStats stats, String attackSprites) {
        super(game);
        this.attackValue = stats.attackValue();
        this.attackSprites = attackSprites;
        attackArea = new Box(0, 0, stats.reach(), stats.reach());
        knockBackPower = stats.knockBackPower();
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

    /** True if it can cut trees. */
    public final boolean cutsTrees() {
        return powerAgainst(Material.WOOD) > 0;
    }

    @Override
    public void useFromInventory(Player player) {
        player.equip(this);
    }
}
