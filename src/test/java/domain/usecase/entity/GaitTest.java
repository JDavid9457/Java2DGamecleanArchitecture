package domain.usecase.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import domain.model.geometry.Direction;

/** Legs move with the ground covered and rest when they stop. */
class GaitTest {

    private static final int STEPS = 8;

    private final SpriteSet pictures = SpriteSet.striding("npc/ana", STEPS);
    private final Gait gait = new Gait();

    private String now() {
        return gait.picture(pictures, Direction.LEFT).name();
    }

    @Test
    void someoneWhoHasNotMovedStands() {
        gait.advance(0);

        assertEquals("npc/ana_left_1", now());
    }

    @Test
    void walkingShowsAllTheSteps() {
        Set<String> seen = new HashSet<>();
        for (int frame = 0; frame < 200; frame++) {
            gait.advance(1);
            seen.add(now());
        }

        assertEquals(STEPS, seen.size());
    }

    @Test
    void aShortStopDoesNotShowAndALongOneDoes() {
        gait.advance(30);
        String walking = now();

        gait.advance(0);
        assertEquals(walking, now());

        for (int frame = 0; frame < 20; frame++) {
            gait.advance(0);
        }
        assertEquals("npc/ana_left_1", now());
    }
}
