package domain.usecase.save;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import domain.usecase.save.gateway.WorldToSave;
import domain.model.save.SaveSection;
import domain.model.save.gateway.Saveable;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.monster.RobotKindUseCase;
import domain.usecase.monster.RobotUseCase;
import domain.usecase.world.WorldUseCase;

/**
 * The robots on the player's side: where they are and how much life they have
 * left. They come back protecting the player. It is read after the world,
 * which puts every monster back as in a new game.
 */
public class AllySaveUseCase implements Saveable {

    private static final String KEY = "allies";
    private static final String ROBOTS = "robots";
    private static final String X = "x";
    private static final String Y = "y";
    private static final String LIFE = "life";
    // Not there in the saves from when there was only one
    private static final String MODEL = "model";

    private final WorldToSave game;
    private final Function<RobotKindUseCase, RobotUseCase> factory;

    /**
     * @param game    where the robots are, not null
     * @param factory makes a new robot of a model, not null
     */
    public AllySaveUseCase(WorldToSave game, Function<RobotKindUseCase, RobotUseCase> factory) {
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
        for (int map = 0; map < WorldUseCase.MAX_MAPS; map++) {
            for (EntityUseCase monster : game.world().monsters[map]) {
                if (monster instanceof RobotUseCase robotUseCase && robotUseCase.isUnderControl()) {
                    saved.add(new SaveSection().putInt(WorldSaveUseCase.MAP, map).putInt(X, robotUseCase.worldX())
                            .putInt(Y, robotUseCase.worldY()).putInt(LIFE, robotUseCase.life().current())
                            .putString(MODEL, robotUseCase.kind().name()));
                }
            }
        }
        out.putInt(WorldSaveUseCase.LAYOUT, WorldSaveUseCase.CURRENT_LAYOUT).putSections(ROBOTS, saved);
    }

    // On a world drawn in another way their place may be a wall: they do not come back
    @Override
    public void readFrom(SaveSection in) {
        if (WorldSaveUseCase.isCurrentLayout(in)) {
            in.getSections(ROBOTS).forEach(this::bringBack);
        }
    }

    private void bringBack(SaveSection saved) {
        int map = saved.getInt(WorldSaveUseCase.MAP, -1);
        if (map < 0 || map >= WorldUseCase.MAX_MAPS) {
            return;
        }
        RobotUseCase robotUseCase = factory.apply(RobotKindUseCase.named(saved.getString(MODEL, "")));
        robotUseCase.takeOver();
        robotUseCase.moveTo(saved.getInt(X, 0), saved.getInt(Y, 0));
        int whole = robotUseCase.life().max();
        robotUseCase.life().drain(whole - Math.clamp(saved.getInt(LIFE, whole), 1, whole));
        game.world().addMonster(map, robotUseCase);
    }
}
