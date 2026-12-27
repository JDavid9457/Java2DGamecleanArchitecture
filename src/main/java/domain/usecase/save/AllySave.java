package domain.usecase.save;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import domain.model.save.SaveSection;
import domain.model.save.Saveable;
import domain.usecase.entity.Entity;
import domain.usecase.monster.Robot;
import domain.usecase.world.World;

/**
 * The robots on the player's side: where they are and how much life they have
 * left. They come back protecting the player. It is read after the world,
 * which puts every monster back as in a new game.
 */
public class AllySave implements Saveable {

    private static final String KEY = "allies";
    private static final String ROBOTS = "robots";
    private static final String X = "x";
    private static final String Y = "y";
    private static final String LIFE = "life";

    private final WorldToSave game;
    private final Supplier<Robot> factory;

    /**
     * @param game    where the robots are, not null
     * @param factory makes a new robot, not null
     */
    public AllySave(WorldToSave game, Supplier<Robot> factory) {
        this.game = Objects.requireNonNull(game, "game");
        this.factory = Objects.requireNonNull(factory, "factory");
    }

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public void writeTo(SaveSection out) {
        List<SaveSection> saved = new ArrayList<>();
        for (int map = 0; map < World.MAX_MAPS; map++) {
            for (Entity monster : game.world().monsters[map]) {
                if (monster instanceof Robot robot && robot.isUnderControl()) {
                    saved.add(new SaveSection().putInt(WorldSave.MAP, map).putInt(X, robot.worldX())
                            .putInt(Y, robot.worldY()).putInt(LIFE, robot.life().current()));
                }
            }
        }
        out.putInt(WorldSave.LAYOUT, WorldSave.CURRENT_LAYOUT).putSections(ROBOTS, saved);
    }

    // On a world drawn in another way their place may be a wall: they do not come back
    @Override
    public void readFrom(SaveSection in) {
        if (WorldSave.isCurrentLayout(in)) {
            in.getSections(ROBOTS).forEach(this::bringBack);
        }
    }

    private void bringBack(SaveSection saved) {
        int map = saved.getInt(WorldSave.MAP, -1);
        if (map < 0 || map >= World.MAX_MAPS) {
            return;
        }
        Robot robot = factory.get();
        robot.takeOver();
        robot.moveTo(saved.getInt(X, 0), saved.getInt(Y, 0));
        int whole = robot.life().max();
        robot.life().drain(whole - Math.clamp(saved.getInt(LIFE, whole), 1, whole));
        game.world().addMonster(map, robot);
    }
}
