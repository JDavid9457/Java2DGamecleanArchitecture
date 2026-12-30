package domain.usecase.entity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.model.geometry.Direction;
import org.junit.jupiter.api.Test;

class ShieldGuardUseCaseTest {

    private final ShieldGuardUseCase guard = new ShieldGuardUseCase();

    @Test
    void aLoweredShieldBlocksNothing() {
        assertFalse(guard.blocks(Direction.UP, Direction.UP));
        assertFalse(guard.isParryTime());
    }

    @Test
    void aRaisedShieldBlocksOnlyWhatComesFromTheFront() {
        guard.hold();

        assertTrue(guard.blocks(Direction.LEFT, Direction.LEFT));
        assertFalse(guard.blocks(Direction.LEFT, Direction.RIGHT), "from the back");
        assertFalse(guard.blocks(Direction.LEFT, Direction.UP), "from the side");
    }

    @Test
    void onlyTheFirstFramesAfterRaisingItAreAParry() {
        guard.hold();
        assertTrue(guard.isParryTime());

        for (int frame = 1; frame <= ShieldGuardUseCase.PARRY_FRAMES; frame++) {
            guard.hold();
        }
        assertFalse(guard.isParryTime());
        assertTrue(guard.isUp());
    }

    @Test
    void loweringAndRaisingAgainGivesANewChanceToParry() {
        for (int frame = 0; frame < ShieldGuardUseCase.PARRY_FRAMES * 2; frame++) {
            guard.hold();
        }
        guard.lower();
        guard.hold();

        assertTrue(guard.isParryTime());
    }
}
