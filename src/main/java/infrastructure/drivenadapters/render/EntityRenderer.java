package infrastructure.drivenadapters.render;

import java.awt.Graphics2D;

import domain.usecase.object.WorldObjectUseCase;

/**
 * Contract for drawing one kind of entity. A renderer only reads the
 * entity: it must never change its state.
 */
public interface EntityRenderer<T extends WorldObjectUseCase> {

    /**
     * @param g2     where to draw, not null
     * @param entity what to draw, not null
     */
    void draw(Graphics2D g2, T entity);

    /**
     * Draws its shadow on the ground, before anything that stands on it. By default it has none.
     *
     * @param g2      where to draw, not null
     * @param entity  whose shadow, not null
     * @param shadows draws the shadow of a picture, not null
     */
    default void drawShadow(Graphics2D g2, T entity, ShadowPainter shadows) {
        // Things lying on the floor have no shadow
    }
}
