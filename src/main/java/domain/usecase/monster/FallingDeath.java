package domain.usecase.monster;

import java.util.Objects;
import java.util.function.Function;
import java.util.random.RandomGenerator;

import domain.contracts.DeathStyle;
import domain.model.entity.ParticleStyle;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.gateways.GameEvents;
import domain.model.pathfinding.GridPoint;
import domain.usecase.entity.SeveredPart;
import domain.usecase.item.Gun;
import domain.usecase.object.WorldObject;
import domain.usecase.world.World;

/**
 * It falls to the ground and its gun flies out of its hands; now and then its
 * finger is still on the trigger and a last burst goes up in the air (it hurts
 * nobody). It lies there for a while, blinks and disappears; the gun stays
 * where it lands, for whoever wants it.
 */
public class FallingDeath implements DeathStyle {

    private static final int LAST_BURST_ONE_IN = 3;
    private static final int LAST_SHOTS = 3;
    private static final int SHOT_FRAMES = 8;
    private static final ParticleStyle FLASHES = new ParticleStyle(0xFFD25A, 4, 3, 10);

    private final DeathStyle lying;
    private final Function<GameEvents, Gun> maker;
    private final RandomGenerator random;
    private boolean lastBurst;
    private Gun gun;
    private SeveredPart flying;

    /**
     * @param fallen how it looks on the ground, not null
     * @param maker  makes the gun that flies off, not null
     * @param random decides whether there is a last burst, not null
     */
    public FallingDeath(Sprite fallen, Function<GameEvents, Gun> maker, RandomGenerator random) {
        this.lying = new LyingDeath(fallen);
        this.maker = Objects.requireNonNull(maker, "maker");
        this.random = Objects.requireNonNull(random, "random");
    }

    @Override
    public boolean advance(Monster dying, int frame) {
        if (frame == 1) {
            loseGun(dying);
        } else if (frame == SeveredPart.FLIGHT_FRAMES + 1) {
            landGun(dying);
        }
        if (lastBurst && frame % SHOT_FRAMES == 0 && frame <= LAST_SHOTS * SHOT_FRAMES) {
            dying.surroundings().events().playSound(SoundId.GUNSHOT);
            dying.burst(FLASHES);
        }
        return lying.advance(dying, frame);
    }

    private void loseGun(Monster dying) {
        lastBurst = random.nextInt(LAST_BURST_ONE_IN) == 0;
        dying.lowerWeapon();
        gun = maker.apply(dying.surroundings().events());
        gun.loseHold();
        flying = new SeveredPart(dying.surroundings(), dying, gun.image(), dying.direction().opposite());
        dying.surroundings().world().particles.add(flying);
    }

    // Where nobody could take it (a wall, the water), it stays by its owner
    private void landGun(Monster dying) {
        flying.vanish();
        GridPoint place = dying.senses().tileOf(flying);
        World world = dying.surroundings().world();
        boolean outOfReach = dying.surroundings().tileMap().isSolid(world.currentMap(), place.col(), place.row());
        WorldObject where = outOfReach ? dying : flying;
        gun.moveTo(where.worldX(), where.worldY());
        world.addObject(world.currentMap(), gun);
    }

    @Override
    public boolean hides(int frame) {
        return lying.hides(frame);
    }
}
