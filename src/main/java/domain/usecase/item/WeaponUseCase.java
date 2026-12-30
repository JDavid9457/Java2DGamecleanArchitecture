package domain.usecase.item;

import java.util.Optional;

import domain.usecase.item.gateway.ItemUser;
import domain.model.character.Edge;
import domain.model.game.Material;
import domain.model.game.SoundId;
import domain.model.game.gateway.GameEvents;
import domain.model.geometry.Box;
import domain.model.item.SwingTiming;
import domain.model.item.WeaponStat;
import domain.model.item.WeaponStats;

/** Held in the weapon hand. Selecting it in the inventory equips it. */
public abstract class WeaponUseCase extends ItemUseCase {

    // What each upgrade adds to its price
    private static final int UPGRADE_WORTH = 120;
    private static final int SILENCER_WORTH = 300;
    // What each level of power adds to the push
    private static final int PUSH_STEP = 2;
    private static final double FRAMES_PER_SECOND = 60;

    private final int attackValue;
    private final String attackSprites;
    private final Box attackArea;
    private final int knockBackPower;
    private final TuningUseCase tuningUseCase = new TuningUseCase();

    /**
     * @param events        the game
     * @param stats         attack value, reach in pixels and knock back power
     * @param attackSprites base name of the player's swing images with this weapon
     */
    protected WeaponUseCase(GameEvents events, WeaponStats stats, String attackSprites) {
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
        return pushAt(tuningUseCase.level(WeaponStat.POWER));
    }

    /** Multiplied by the player's strength to get the attack. */
    public int attackValue() {
        return attackValue + tuningUseCase.level(WeaponStat.DAMAGE);
    }

    private int pushAt(int level) {
        return knockBackPower + level * PUSH_STEP;
    }

    /**
     * One of its numbers, as it would be at some level.
     *
     * @param stat  not null
     * @param level 0 to {@link TuningUseCase#MOST}
     * @return attack value, push, hits a second or tiles, &gt;= 0
     */
    public double measure(WeaponStat stat, int level) {
        return switch (stat) {
            case DAMAGE -> attackValue + level;
            case POWER -> pushAt(level);
            case RATE -> FRAMES_PER_SECOND / swingTiming().faster(level).endFrame();
            case RANGE -> 0;
        };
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

    /** @return how long a swing takes with what has been improved in it */
    public final SwingTiming currentTiming() {
        return swingTiming().faster(tuningUseCase.level(WeaponStat.RATE));
    }

    /** @return how long a swing takes as it was made; heavy tools are slower */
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
    public Optional<OverheatUseCase> overheat() {
        return Optional.empty();
    }

    /** True if it is too hot to use now. */
    public final boolean isHot() {
        return overheat().map(OverheatUseCase::isHot).orElse(false);
    }

    /** True if it can cut trees. */
    public final boolean cutsTrees() {
        return powerAgainst(Material.WOOD) > 0;
    }

    /** @return what has been done to it in the workshop, never null */
    public final TuningUseCase tuning() {
        return tuningUseCase;
    }

    /** @return false if there is nothing to swing: empty hands */
    public boolean canFight() {
        return true;
    }

    /**
     * @param stat not null
     * @return true if that number means something in this weapon, so it can be improved
     */
    public boolean hasStat(WeaponStat stat) {
        return canFight() && stat != WeaponStat.RANGE;
    }

    /** @return true if a silencer fits on it */
    public boolean canBeSilenced() {
        return false;
    }

    /** An improved one does not mix with the others: they would all be improved, or none. */
    @Override
    public final boolean isLike(ItemUseCase other) {
        return super.isLike(other) && other instanceof WeaponUseCase weaponUseCase
                && weaponUseCase.tuningUseCase.isLike(tuningUseCase);
    }

    @Override
    public final String mark() {
        return tuningUseCase.total() == 0 ? "" : "+" + tuningUseCase.total();
    }

    @Override
    public int price() {
        return super.price() + tuningUseCase.total() * UPGRADE_WORTH + (tuningUseCase.isSilenced() ? SILENCER_WORTH
                : 0);
    }

    @Override
    public void useFromInventory(ItemUser user) {
        user.equip(this);
    }
}
