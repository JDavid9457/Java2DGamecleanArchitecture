package domain.usecase.entity;

import java.util.function.Predicate;

import domain.model.character.Edge;
import domain.model.game.SoundId;
import domain.model.text.GameText;
import domain.usecase.entity.gateway.Surroundings;

/**
 * A blast that hurts the player (their shield can stop it) and every monster
 * near it, and is then seen for a moment. It can also tear parts off the
 * monsters, or set off another one that explodes when it dies. One that comes
 * from the player's side does nothing to their robots.
 */
public class ExplosionUseCase extends AreaEffectUseCase {

    /** How far it reaches, in pixels between centers (a tile is 48). */
    public static final int REACH = 84;
    private static final int PLAYER_DAMAGE = 4;
    private static final int MONSTER_DAMAGE = 8;
    private static final int PICTURES = 4;
    private static final int PICTURE_FRAMES = 6;
    private static final String IMAGES = "effect/explosion_";

    private int frames;

    private ExplosionUseCase(Surroundings game, EntityUseCase origin) {
        super(game, origin, IMAGES);
        name = GameText.EXPLOSION;
        attack = PLAYER_DAMAGE;
    }

    /**
     * Something blows up: everyone near is hurt at once.
     *
     * @param game   the place, not null
     * @param origin what blows up; it is not hurt itself. Not null
     */
    public static void at(Surroundings game, EntityUseCase origin) {
        at(game, origin, game.player().combat().forceNow(MONSTER_DAMAGE));
    }

    /**
     * Something blows up: everyone near is hurt at once.
     *
     * @param game     the place, not null
     * @param origin   what blows up; it is not hurt itself. Not null
     * @param strength how hard it hits the monsters, &gt;= 0
     */
    public static void at(Surroundings game, EntityUseCase origin, int strength) {
        ExplosionUseCase blast = new ExplosionUseCase(game, origin);
        blast.hurtMonsters(strength, victim -> true);
        if (blast.reaches(game.player(), REACH)) {
            game.player().combat().takeHit(blast);
        }
    }

    /**
     * Something the player threw or shot blows up: everyone near is hurt at once, and the trees fall.
     *
     * @param game     the place, not null
     * @param origin   what blows up; it is not hurt itself. Not null
     * @param strength how hard it hits the monsters, &gt;= 0
     */
    public static void fellingTrees(Surroundings game, EntityUseCase origin, int strength) {
        game.player().combat().blastTrees(origin);
        at(game, origin, strength);
    }

    /**
     * Something of the player's own side blows up: only their enemies are hurt, not the animals.
     *
     * @param game     the place, not null
     * @param origin   what blows up, not null
     * @param strength how hard it hits the monsters, &gt;= 0
     */
    public static void sparingThePlayer(Surroundings game, EntityUseCase origin, int strength) {
        new ExplosionUseCase(game, origin).hurtMonsters(strength, victim -> !victim.isAnimal());
    }

    private void hurtMonsters(int strength, Predicate<EntityUseCase> reaches) {
        emitSound(SoundId.EXPLOSION);
        forEachMonsterWithin(REACH, i -> {
            EntityUseCase victim = game.world().monstersHere()[i];
            if (reaches.test(victim)) {
                game.player().combat().damageMonster(i, new PlayerCombatUseCase.Hit(strength, 0,
                        impactOn(victim, Edge.BLAST)));
            }
        });
        spreadOut();
        game.world().particles.add(this);
    }

    @Override
    public void update() {
        frames++;
        int picture = frames / PICTURE_FRAMES + 1;
        if (picture > PICTURES) {
            vanish();
        } else {
            showPicture(picture);
        }
    }

    // In front of everyone it covers
    @Override
    public int depth() {
        return worldY + TILES * game.dimensions().tileSize();
    }
}
