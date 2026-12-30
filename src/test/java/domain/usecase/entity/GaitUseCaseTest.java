package domain.usecase.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import domain.model.geometry.Direction;

/** Legs move with the ground covered and rest when they stop. */
class GaitUseCaseTest {

    private static final int STEPS = 8;

    private final SpriteSetUseCase pictures = SpriteSetUseCase.striding("npc/ana", STEPS);
    private final GaitUseCase gaitUseCase = new GaitUseCase();

    private String now() {
        return gaitUseCase.picture(pictures, Direction.LEFT).name();
    }

    @Test
    void someoneWhoHasNotMovedStands() {
        gaitUseCase.advance(0);

        assertEquals("npc/ana_left_1", now());
    }

    @Test
    void walkingShowsAllTheSteps() {
        Set<String> seen = new HashSet<>();
        for (int frame = 0; frame < 200; frame++) {
            gaitUseCase.advance(1);
            seen.add(now());
        }

        assertEquals(STEPS, seen.size());
    }

    @Test
    void aShortStopDoesNotShowAndALongOneDoes() {
        gaitUseCase.advance(30);
        String walking = now();

        gaitUseCase.advance(0);
        assertEquals(walking, now());

        for (int frame = 0; frame < 20; frame++) {
            gaitUseCase.advance(0);
        }
        assertEquals("npc/ana_left_1", now());
    }
}
