package domain.usecase.input;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import domain.model.geometry.Box;
import domain.model.menu.MenuArea;

class MenuAreaTest {

    // A bar 100 px wide starting at x = 200: ten parts of 10 px
    private final MenuArea bar = MenuArea.slider(1, new Box(200, 50, 100, 20));

    @Test
    void eachPartOfTheBarGivesItsLevel() {
        assertEquals(1, bar.levelAt(200, 10));
        assertEquals(1, bar.levelAt(209, 10));
        assertEquals(2, bar.levelAt(210, 10));
        assertEquals(10, bar.levelAt(299, 10));
    }

    @Test
    void leftOfTheBarIsSilentAndRightOfItIsFull() {
        assertEquals(0, bar.levelAt(150, 10));
        assertEquals(10, bar.levelAt(400, 10));
    }

    @Test
    void factoriesSetTheKind() {
        Box box = new Box(0, 0, 10, 10);
        assertEquals(MenuArea.Kind.OPTION, MenuArea.option(2, box).kind());
        assertEquals(MenuArea.Kind.SLIDER, MenuArea.slider(2, box).kind());
        assertEquals(-1, MenuArea.step(2, box, -1).steps());
    }

    @Test
    void contractRejectsBadArguments() {
        assertThrows(NullPointerException.class, () -> MenuArea.option(0, null));
        assertThrows(IllegalArgumentException.class, () -> bar.levelAt(210, 0));
    }
}
