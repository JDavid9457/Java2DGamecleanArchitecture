package domain.usecase.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import domain.model.character.BodyPart;
import domain.model.character.Edge;
import domain.model.geometry.Direction;

/** Where a hit lands depends on the way it goes, its line and where the target faces. */
class HitZoneUseCaseTest {

    @ParameterizedTest(name = "a hit going {0}, off by ({1}, {2}), on one that faces {3} reaches {4}")
    @CsvSource({
            "RIGHT, -40, -20, LEFT,  HEAD",
            "LEFT,   40, -20, DOWN,  HEAD",
            "RIGHT, -40,  20, LEFT,  LEGS",
            "RIGHT, -40,   0, DOWN,  RIGHT_ARM",
            "LEFT,   40,   0, DOWN,  LEFT_ARM",
            "RIGHT, -40,   0, UP,    LEFT_ARM",
            "UP,      0,  40, DOWN,  HEAD",
            "DOWN,    8, -40, DOWN,  HEAD",
            "UP,    -20,  40, DOWN,  RIGHT_ARM",
            "UP,     20,  40, DOWN,  LEFT_ARM",
            "UP,     20,  40, UP,    RIGHT_ARM",
            "UP,     20,  40, LEFT,  LEFT_ARM" })
    void theLineOfTheHitDecidesThePart(Direction way, int offX, int offY, Direction facing, BodyPart expected) {
        EntityUseCase target = new EntityUseCase(null);
        target.moveTo(480, 480);
        target.face(facing);

        assertEquals(expected, HitZoneUseCase.reachedBy(new ImpactUseCase(way, 480 + offX, 480 + offY, Edge.CUTTING),
                target));
    }
}
