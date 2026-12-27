package infrastructure.drivenadapters.render;

import java.awt.Graphics2D;

import domain.usecase.object.WorldObject;

/**
 * Contract for drawing one kind of entity. A renderer only reads the
 * entity: it must never change its state.
 */
public interface EntityRenderer<T extends WorldObject> {

    /**
     * @param g2     where to draw, not null
     * @param entity what to draw, not null
     */
    void draw(Graphics2D g2, T entity);
}
