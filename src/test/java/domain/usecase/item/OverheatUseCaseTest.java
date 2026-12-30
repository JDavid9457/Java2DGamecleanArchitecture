package domain.usecase.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import domain.model.item.SwingTiming;

class OverheatUseCaseTest {

    private final OverheatUseCase heat = new OverheatUseCase(3, 10);

    @Test
    void theThirdTreeMakesItHot() {
        assertFalse(heat.treeCut());
        assertFalse(heat.treeCut());
        assertTrue(heat.treeCut());

        assertTrue(heat.isHot());
        assertEquals(1.0, heat.heatLeft());
    }

    @Test
    void itCoolsDownFrameByFrame() {
        heat.treeCut();
        heat.treeCut();
        heat.treeCut();

        for (int frame = 0; frame < 9; frame++) {
            heat.tick();
        }
        assertTrue(heat.isHot());

        heat.tick();
        assertFalse(heat.isHot());
        assertEquals(0, heat.treesCut());
    }

    @Test
    void treesWhileHotDoNotCount() {
        heat.treeCut();
        heat.treeCut();
        heat.treeCut();

        assertFalse(heat.treeCut());
        assertEquals(0, heat.treesCut());
    }

    @Test
    void contractRejectsBadNumbers() {
        assertThrows(IllegalArgumentException.class, () -> new OverheatUseCase(0, 10));
        assertThrows(IllegalArgumentException.class, () -> new OverheatUseCase(3, 0));
        assertThrows(IllegalArgumentException.class, () -> new SwingTiming(0, 10));
        assertThrows(IllegalArgumentException.class, () -> new SwingTiming(10, 10));
    }
}
