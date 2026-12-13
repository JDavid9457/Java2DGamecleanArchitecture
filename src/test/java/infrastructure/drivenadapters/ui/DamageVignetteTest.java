package infrastructure.drivenadapters.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.model.character.Gauge;
import org.junit.jupiter.api.Test;

/** The screen goes red only when badly hurt, and redder the less life is left. */
class DamageVignetteTest {

    private static Gauge lifeLeft(int current, int max) {
        Gauge life = new Gauge(max);
        life.drain(max - current);
        return life;
    }

    @Test
    void fromHalfLifeUpTheScreenIsClear() {
        assertEquals(0f, DamageVignette.danger(lifeLeft(12, 12)));
        assertEquals(0f, DamageVignette.danger(lifeLeft(6, 12)));
    }

    @Test
    void theLessLifeTheRedder() {
        float hurt = DamageVignette.danger(lifeLeft(5, 12));
        float worse = DamageVignette.danger(lifeLeft(3, 12));

        assertTrue(hurt > 0f && hurt < worse);
    }

    @Test
    void atTheLastPointItIsAsRedAsItGets() {
        assertEquals(1f, DamageVignette.danger(lifeLeft(1, 12)));
        assertEquals(1f, DamageVignette.danger(lifeLeft(0, 12)));
    }
}
