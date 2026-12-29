package domain.model.character;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import domain.model.validation.Preconditions;

/** A body that can lose its parts: how much each one can still take, and which ones are left. */
public class Body {

    private final Map<BodyPart, Integer> endurance = new EnumMap<>(BodyPart.class);

    /**
     * A whole body.
     *
     * @param toughness how much each part takes before it is lost, &gt;= 1; a part that is not in it is never lost
     * @throws IllegalArgumentException if a number is less than 1
     */
    public Body(Map<BodyPart, Integer> toughness) {
        toughness.forEach((part, takes) -> endurance.put(part, Preconditions.requirePositive(takes, part.name())));
    }

    /**
     * Something hits one of its parts.
     *
     * @param part     not null
     * @param strength how hard, &gt;= 0
     * @return true if the part is lost with this hit; false if it holds or was already gone
     * @throws IllegalArgumentException if strength is negative
     */
    public boolean hit(BodyPart part, int strength) {
        Preconditions.requireNonNegative(strength, "strength");
        Objects.requireNonNull(part, "part");
        if (!endurance.containsKey(part) || !has(part)) {
            return false;
        }
        endurance.merge(part, -strength, Integer::sum);
        return !has(part);
    }

    /** @return true if it still has that part */
    public boolean has(BodyPart part) {
        return endurance.getOrDefault(part, 1) > 0;
    }

    /** @return the parts it has lost, in the order of {@link BodyPart}; empty if it is whole */
    public List<BodyPart> lost() {
        return Arrays.stream(BodyPart.values()).filter(part -> !has(part)).toList();
    }

    /** @return how many arms are left, 0 to 2 */
    public int arms() {
        return (has(BodyPart.LEFT_ARM) ? 1 : 0) + (has(BodyPart.RIGHT_ARM) ? 1 : 0);
    }
}
