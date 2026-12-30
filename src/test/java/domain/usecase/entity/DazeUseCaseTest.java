package domain.usecase.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DazeUseCaseTest {

    private final DazeUseCase dazeUseCase = new DazeUseCase();

    @Test
    void knockedOutUntilTheTimeIsUp() {
        dazeUseCase.knockOut(2);
        assertEquals(DazeUseCase.Kind.KNOCKED_OUT, dazeUseCase.kind());

        dazeUseCase.tick();
        assertTrue(dazeUseCase.isDazed());
        dazeUseCase.tick();
        assertFalse(dazeUseCase.isDazed());
        assertEquals(DazeUseCase.Kind.NONE, dazeUseCase.kind());
    }

    @Test
    void aNewDazeReplacesTheOldOne() {
        dazeUseCase.knockOut(100);
        dazeUseCase.makeDizzy(5);

        assertEquals(DazeUseCase.Kind.DIZZY, dazeUseCase.kind());
    }

    @Test
    void zeroFramesWakesItUp() {
        dazeUseCase.makeDizzy(10);
        dazeUseCase.knockOut(0);

        assertFalse(dazeUseCase.isDazed());
    }

    @Test
    void contractRejectsNegativeFrames() {
        assertThrows(IllegalArgumentException.class, () -> dazeUseCase.knockOut(-1));
        assertThrows(IllegalArgumentException.class, () -> dazeUseCase.makeDizzy(-1));
    }
}
