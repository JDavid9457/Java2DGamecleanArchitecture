package domain.usecase.item;

import java.util.EnumMap;
import java.util.Map;

import domain.model.item.WeaponStat;

/** What has been done to a weapon in the workshop: the level of each number, and the silencer. */
public final class TuningUseCase {

    /** The most each number can be improved. */
    public static final int MOST = 3;

    private final Map<WeaponStat, Integer> levels = new EnumMap<>(WeaponStat.class);
    private boolean silenced;

    /**
     * @param stat not null
     * @return how many times it has been improved, 0 to {@link #MOST}
     */
    public int level(WeaponStat stat) {
        return levels.getOrDefault(stat, 0);
    }

    /**
     * @param stat  not null
     * @param level how many times it has been improved; kept within 0 and {@link #MOST}
     */
    public void setLevel(WeaponStat stat, int level) {
        levels.put(stat, Math.clamp(level, 0, MOST));
    }

    /** @return the improvements of all its numbers together, &gt;= 0 */
    public int total() {
        return levels.values().stream().mapToInt(Integer::intValue).sum();
    }

    /** @return true if it has a silencer on */
    public boolean isSilenced() {
        return silenced;
    }

    /** @param silenced true to put the silencer on, false to take it off */
    public void setSilenced(boolean silenced) {
        this.silenced = silenced;
    }

    /** @param other whose levels and silencer it takes, not null */
    public void copyFrom(TuningUseCase other) {
        for (WeaponStat stat : WeaponStat.values()) {
            setLevel(stat, other.level(stat));
        }
        silenced = other.silenced;
    }

    /**
     * @param other not null
     * @return true if exactly the same has been done to both
     */
    public boolean isLike(TuningUseCase other) {
        for (WeaponStat stat : WeaponStat.values()) {
            if (level(stat) != other.level(stat)) {
                return false;
            }
        }
        return silenced == other.silenced;
    }
}
