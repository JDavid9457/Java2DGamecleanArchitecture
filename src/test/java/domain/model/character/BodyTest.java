package domain.model.character;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class BodyTest {

    private final Body body = new Body(Map.of(BodyPart.LEFT_ARM, 5, BodyPart.LEGS, 3));

    @Test
    void aPartIsLostOnlyWhenItCannotTakeMore() {
        assertFalse(body.hit(BodyPart.LEFT_ARM, 4));
        assertTrue(body.has(BodyPart.LEFT_ARM));

        assertTrue(body.hit(BodyPart.LEFT_ARM, 4));

        assertFalse(body.has(BodyPart.LEFT_ARM));
        assertEquals(1, body.arms());
        assertEquals(List.of(BodyPart.LEFT_ARM), body.lost());
    }

    @Test
    void aLostPartIsNotLostAgain() {
        body.hit(BodyPart.LEGS, 3);

        assertFalse(body.hit(BodyPart.LEGS, 3));
    }

    @Test
    void aPartWithoutToughnessIsNeverLost() {
        assertFalse(body.hit(BodyPart.HEAD, 1000));
        assertTrue(body.has(BodyPart.HEAD));
    }

    @Test
    void rejectsWrongNumbers() {
        Map<BodyPart, Integer> weak = Map.of(BodyPart.HEAD, 0);

        assertThrows(IllegalArgumentException.class, () -> new Body(weak));
        assertThrows(IllegalArgumentException.class, () -> body.hit(BodyPart.LEGS, -1));
    }
}
