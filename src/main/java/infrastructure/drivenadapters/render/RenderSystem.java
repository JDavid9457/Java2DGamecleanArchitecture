package infrastructure.drivenadapters.render;

import java.awt.Graphics2D;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import domain.usecase.entity.Entity;
import domain.usecase.entity.Particle;
import domain.usecase.entity.Player;
import domain.usecase.item.Item;
import domain.usecase.object.WorldObject;
import domain.usecase.tile.InteractiveTile;
import domain.usecase.view.WorldView;

/**
 * Chooses how to draw each entity. A new kind of entity gets its own look by
 * registering a renderer; nothing else has to change (open/closed principle).
 * If a class has no renderer, the one of its closest parent class is used.
 */
public class RenderSystem {

    private final Map<Class<?>, EntityRenderer<WorldObject>> renderers = new HashMap<>();

    public RenderSystem(WorldView game, SpriteRepository sprites) {
        Camera camera = new Camera(game);
        register(Entity.class, new CharacterRenderer(game, camera, sprites));
        register(Item.class, new ItemRenderer(camera, sprites));
        register(Player.class, new PlayerRenderer(game, sprites));
        register(Particle.class, new ParticleRenderer(camera));
        register(InteractiveTile.class, new InteractiveTileRenderer(camera, sprites, new Sway(game)));
    }

    /**
     * @param type     kind of entity (its subclasses use it too), not null
     * @param renderer how to draw it, not null
     * @throws NullPointerException if an argument is null
     */
    public final <T extends WorldObject> void register(Class<T> type, EntityRenderer<? super T> renderer) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(renderer, "renderer");
        renderers.put(type, new EntityRenderer<>() {
            @Override
            public void draw(Graphics2D g2, WorldObject entity) {
                renderer.draw(g2, type.cast(entity));
            }

            @Override
            public void drawShadow(Graphics2D g2, WorldObject entity, ShadowPainter shadows) {
                renderer.drawShadow(g2, type.cast(entity), shadows);
            }
        });
    }

    /**
     * @param g2     where to draw, not null
     * @param entity what to draw, not null
     */
    public void draw(Graphics2D g2, WorldObject entity) {
        rendererFor(entity.getClass()).draw(g2, entity);
    }

    /** Draws the shadow of an entity, if it has one. */
    public void drawShadow(Graphics2D g2, WorldObject entity, ShadowPainter shadows) {
        rendererFor(entity.getClass()).drawShadow(g2, entity, shadows);
    }

    private EntityRenderer<WorldObject> rendererFor(Class<?> type) {
        Class<?> current = type;
        while (!renderers.containsKey(current)) {
            current = current.getSuperclass();
        }
        EntityRenderer<WorldObject> renderer = renderers.get(current);
        renderers.putIfAbsent(type, renderer); // remember it for next time
        return renderer;
    }
}
