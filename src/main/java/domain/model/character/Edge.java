package domain.model.character;

import java.util.Objects;

/** How well a weapon tears off each part of a body: its strength is multiplied by these numbers. */
public enum Edge {
    /** Stones, fire: it hurts, but it does not tear anything off. */
    BLUNT(0, 0, 0),
    /** Bullets, axe, chainsaw: strong enough by themselves, the same everywhere. */
    CUTTING(1, 1, 1),
    /** The sword: made for heads and arms; legs are harder. */
    SWORD(2, 2, 1),
    /** The pickaxe: it does not cut, it bursts heads. */
    SPIKE(3, 1, 1),
    /** The laser gun: it burns through flesh, and machines get more than they can take. */
    ENERGY(1, 1, 1),
    /** An explosion: it tears off anything, and sets off machines. */
    BLAST(1, 1, 1);

    private final int onHead;
    private final int onArms;
    private final int onLegs;

    Edge(int onHead, int onArms, int onLegs) {
        this.onHead = onHead;
        this.onArms = onArms;
        this.onLegs = onLegs;
    }

    /** @return true if a machine broken by it blows up instead of just stopping */
    public boolean overloadsMachines() {
        return this == ENERGY || this == BLAST;
    }

    /**
     * @param part     the part that is hit, not null
     * @param strength attack power of the hit, &gt;= 0
     * @return how much that part is worn out, &gt;= 0
     */
    public int wear(BodyPart part, int strength) {
        return strength * switch (Objects.requireNonNull(part, "part")) {
            case HEAD -> onHead;
            case LEFT_ARM, RIGHT_ARM -> onArms;
            case LEGS -> onLegs;
        };
    }
}
