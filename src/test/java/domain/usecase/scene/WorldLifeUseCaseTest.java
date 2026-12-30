package domain.usecase.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.SoundId;
import domain.model.map.Region;
import domain.model.text.GameText;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.input.UiStateUseCase;
import domain.usecase.monster.GreenSlimeUseCase;
import domain.usecase.time.GameClockUseCase;

class WorldLifeUseCaseTest {

    private static final int TILE = 48;
    private static final int MINUTE = 60 * 60;

    private final FakePorts.Events events = new FakePorts.Events();
    private final GameContextUseCase game = GameContextUseCase.create(new GameDimensions(TILE, new GridSize(20, 12)),
            FakePorts.ports(), new UiStateUseCase(), events);
    private final GameClockUseCase clock = new GameClockUseCase();
    private final WorldLifeUseCase life = new WorldLifeUseCase(game, clock, new Random(3));

    @BeforeEach
    void nobodyAbout() {
        Arrays.fill(game.world().monsters[0], null);
    }

    private void stay(int col, int row, int frames) {
        game.player().moveTo(col * TILE, row * TILE);
        for (int i = 0; i < frames; i++) {
            life.update();
        }
    }

    private List<GreenSlimeUseCase> slimes() {
        return Arrays.stream(game.world().monsters[0]).filter(GreenSlimeUseCase.class::isInstance)
                .map(GreenSlimeUseCase.class::cast).toList();
    }

    @Test
    void slimesComeOutInTheirWoodsUpToALimit() {
        stay(125, 30, 2 * MINUTE);

        assertEquals(WorldLifeUseCase.MOST_SLIMES, slimes().size());
        slimes().forEach(slime -> assertTrue(Region.SLIME_WOODS.contains(slime.senses().ownTile())));
        slimes().forEach(slime -> assertTrue(Math.abs(slime.worldX() - 125 * TILE) > 10 * TILE
                || Math.abs(slime.worldY() - 30 * TILE) > 6 * TILE, "never before the eyes of the player"));
    }

    @Test
    void noneComesOutNearTheHousesNorAtNight() {
        stay(55, 50, MINUTE);
        stay(57, 29, MINUTE);
        clock.advance(14 * 60);
        stay(125, 30, MINUTE);

        assertEquals(List.of(), slimes());
    }

    @Test
    void theBaseIsHeardOnlyNearItAndFromOutside() {
        stay(50, 50, MINUTE);
        stay(80, 80, MINUTE);
        assertEquals(List.of(), events.sounds);

        stay(100, 82, MINUTE);
        assertTrue(events.sounds.contains(SoundId.GUNSHOT));
    }

    @Test
    void eachPartOfTheWorldSaysItsNameOnce() {
        stay(125, 30, 10);
        stay(100, 40, 10);
        stay(125, 30, 10);
        stay(125, 115, 10);

        assertEquals(List.of(GameText.REGION_SLIME_WOODS.text(), GameText.REGION_FACTORY.text()), events.messages);
    }
}
