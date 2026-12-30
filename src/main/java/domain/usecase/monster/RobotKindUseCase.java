package domain.usecase.monster;

import java.util.Arrays;
import java.util.Optional;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.hack.HackTechnique;
import domain.model.monster.HunterSenses;
import domain.model.monster.RobotBuild;
import domain.model.text.GameText;

/**
 * The models of robots: what each one is called, how it is built and by which
 * way a phone gets into it more easily. A new model is one constant here, its
 * class and its pictures.
 */
public enum RobotKindUseCase {

    /** The hunter with a laser: it has no weak spot. */
    GUARD(GameText.ROBOT, "monster/robot", new RobotBuild(2, 8, 2, 2), new RobotBuild(3, 32, 2, 2)),
    /** Armoured, with two cannons on its shoulder. */
    WAR(GameText.ROBOT_WAR, "monster/robot_war", new RobotBuild(2, 14, 3, 3), new RobotBuild(3, 44, 3, 3)),
    /** A tank that fires missiles: the slowest and the hardest. */
    MISSILE(GameText.ROBOT_MISSILE, "monster/robot_missile", new RobotBuild(1, 22, 3, 4), new RobotBuild(3, 50, 3, 4)),
    /** The other tank, with all its tubes over its head: a little lighter, and it fires twice. */
    ROCKET(GameText.ROBOT_ROCKET, "monster/robot_rocket", new RobotBuild(2, 18, 3, 3), new RobotBuild(3, 46, 3, 3)),
    /** The one of the army with tracks and claws: slow, strong and without a gun. */
    SAPPER(GameText.ROBOT_SAPPER, "monster/robot_sapper", new RobotBuild(1, 18, 4, 3), new RobotBuild(3, 48, 4, 3)),
    /** A forklift that charges with its forks: it works three times as fast. */
    FACTORY(GameText.ROBOT_FACTORY, "monster/robot_factory", new RobotBuild(2, 14, 4, 2), new RobotBuild(3, 40, 4, 2)),
    /** It flies fast, breaks easily and calls the others. */
    DRONE(GameText.ROBOT_DRONE, "monster/robot_drone", new RobotBuild(3, 4, 1, 0), new RobotBuild(4, 18, 1, 1)),
    /** It hurts nobody: it mends whoever is on its side. */
    MEDIC(GameText.ROBOT_MEDIC, "monster/robot_medic", new RobotBuild(2, 8, 0, 1), new RobotBuild(3, 28, 0, 2));

    private final GameText title;
    private final String sprites;
    private final RobotBuild foe;
    private final RobotBuild friend;

    RobotKindUseCase(GameText title, String sprites, RobotBuild foe, RobotBuild friend) {
        this.title = title;
        this.sprites = sprites;
        this.foe = foe;
        this.friend = friend;
    }

    /**
     * @param name what a saved game says, may be the name of no model
     * @return that model, or {@link #GUARD}: the only one there was in the older ones
     */
    public static RobotKindUseCase named(String name) {
        return Arrays.stream(values()).filter(kind -> kind.name().equals(name)).findFirst().orElse(GUARD);
    }

    /**
     * @param game the place, not null
     * @return a new robot of this model, never null
     */
    public RobotUseCase build(Surroundings game) {
        return switch (this) {
            case GUARD -> new RobotUseCase(game);
            case WAR -> new WarRobotUseCase(game);
            case MISSILE, ROCKET -> new MissileRobotUseCase(game, this);
            case SAPPER -> new SapperRobotUseCase(game);
            case FACTORY -> new FactoryRobotUseCase(game);
            case DRONE -> new DroneRobotUseCase(game);
            case MEDIC -> new MedicRobotUseCase(game);
        };
    }

    /** @return the way in that forgives more mistakes; empty if they are all the same */
    public Optional<HackTechnique> weakSpot() {
        return switch (this) {
            case GUARD -> Optional.empty();
            case WAR -> Optional.of(HackTechnique.COMMANDS);
            case MISSILE, ROCKET -> Optional.of(HackTechnique.EXPLOIT);
            case SAPPER -> Optional.of(HackTechnique.PASSWORD);
            case FACTORY -> Optional.of(HackTechnique.CIRCUITS);
            case DRONE -> Optional.of(HackTechnique.SIGNAL);
            case MEDIC -> Optional.of(HackTechnique.PULSE);
        };
    }

    // How far it sees and gives up, and how far it shoots
    HunterSenses senses() {
        return switch (this) {
            case GUARD, MEDIC -> new HunterSenses(6, 10, 7, 0);
            case WAR -> new HunterSenses(7, 11, 7, 0);
            case MISSILE, ROCKET -> new HunterSenses(8, 12, 8, 0);
            case SAPPER -> new HunterSenses(4, 8, SapperRobotUseCase.REACH_TILES, 0);
            case FACTORY -> new HunterSenses(5, 9, 5, 0);
            case DRONE -> new HunterSenses(8, 12, 6, 0);
        };
    }

    int exp() {
        return switch (this) {
            case GUARD -> 6;
            case WAR -> 14;
            case MISSILE, ROCKET -> 18;
            case SAPPER -> 12;
            case FACTORY -> 10;
            case DRONE, MEDIC -> 5;
        };
    }

    GameText title() {
        return title;
    }

    String sprites() {
        return sprites;
    }

    RobotBuild foe() {
        return foe;
    }

    RobotBuild friend() {
        return friend;
    }
}
