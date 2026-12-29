package domain.usecase.monster;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import domain.model.character.Body;
import domain.model.character.BodyPart;
import domain.model.game.Sprite;
import domain.model.geometry.Direction;
import domain.usecase.entity.HitZone;
import domain.usecase.entity.Impact;
import domain.usecase.entity.SeveredPart;

/**
 * The parts of a monster that can come off. It works out which one each hit
 * reaches and how it looks without the ones it has lost; what losing them
 * means is up to each monster.
 */
class Limbs {

    private final Body body;
    private final Map<BodyPart, Sprite> fallen;

    /**
     * @param toughness what each part takes before it comes off, in attack power of the hits that reach it
     * @param folder    where the pictures part_head, part_arm and part_legs are, for example "monster/zombie/"
     */
    Limbs(Map<BodyPart, Integer> toughness, String folder) {
        body = new Body(toughness);
        Sprite arm = Sprite.tile(folder + "part_arm");
        fallen = Map.of(BodyPart.HEAD, Sprite.tile(folder + "part_head"), BodyPart.LEFT_ARM, arm,
                BodyPart.RIGHT_ARM, arm, BodyPart.LEGS, Sprite.tile(folder + "part_legs"));
    }

    /** @return true if it still has that part */
    boolean has(BodyPart part) {
        return body.has(part);
    }

    /** @return how many arms are left, 0 to 2 */
    int arms() {
        return body.arms();
    }

    /**
     * Each weapon wears out in its own way the part it reaches, until it comes off.
     *
     * @param owner    whose they are, not null
     * @param impact   how it is hit, not null
     * @param strength attack power of the hit, &gt;= 0
     * @return the part that comes off with this hit, if one does
     */
    Optional<BodyPart> struck(Monster owner, Impact impact, int strength) {
        BodyPart part = standingInFor(HitZone.reachedBy(impact, owner));
        return body.hit(part, impact.edge().wear(part, strength)) ? Optional.of(part) : Optional.empty();
    }

    // Where one arm is missing, the hit goes on and reaches the other
    private BodyPart standingInFor(BodyPart part) {
        if (part == BodyPart.LEFT_ARM && !body.has(part)) {
            return BodyPart.RIGHT_ARM;
        }
        if (part == BodyPart.RIGHT_ARM && !body.has(part)) {
            return BodyPart.LEFT_ARM;
        }
        return part;
    }

    /**
     * @param whole  base name of its pictures with all its parts
     * @param maimed how the others begin; the lost parts follow, for example "monster/zombie/no_"
     * @return base name of the pictures of what is left of it
     */
    String look(String whole, String maimed) {
        if (body.lost().isEmpty()) {
            return whole;
        }
        return maimed + body.lost().stream().map(gone -> gone.name().toLowerCase(Locale.ROOT))
                .collect(Collectors.joining("_"));
    }

    /** That part flies off its owner, the way the hit was going. */
    void drop(Monster owner, BodyPart part, Direction way) {
        owner.surroundings().world().particles.add(
                new SeveredPart(owner.surroundings(), owner, fallen.get(part), way));
    }
}
