package infrastructure.drivenadapters.ui;

import java.awt.Graphics2D;
import java.awt.Point;

import domain.model.geometry.Box;
import domain.model.menu.MenuArea;
import domain.usecase.input.UiStateUseCase;

/**
 * A value between arrows, "<  1440x864  >": it draws it, and makes the arrows work with the mouse.
 *
 * @param value the text with its arrows, not null
 * @param row   the option they change
 */
record StepArrows(String value, int row) {

    private static final String LEFT_ARROW = "<";
    private static final String RIGHT_ARROW = ">";
    // The arrows are thin: a click this near also counts
    private static final int ARROW_MARGIN = 10;

    /**
     * @param at where its baseline starts
     * @param ui who remembers where the arrows are
     */
    void draw(Graphics2D g2, Point at, UiStateUseCase ui) {
        g2.drawString(value, at.x, at.y);
        Box whole = UiDraw.textArea(g2, value, at, 0);
        Box left = UiDraw.textArea(g2, LEFT_ARROW, at, 0);
        Box right = UiDraw.textArea(g2, RIGHT_ARROW, new Point(whole.right(), at.y), 0)
                .movedBy(-UiDraw.textArea(g2, RIGHT_ARROW, at, 0).width(), 0);
        ui.addMenuArea(MenuArea.step(row, widen(left), -1));
        ui.addMenuArea(MenuArea.step(row, widen(right), 1));
    }

    private static Box widen(Box arrow) {
        return new Box(arrow.x() - ARROW_MARGIN, arrow.y(), arrow.width() + ARROW_MARGIN * 2, arrow.height());
    }
}
