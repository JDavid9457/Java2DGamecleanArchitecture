package infrastructure.drivenadapters.render;

import java.awt.Color;
import java.awt.Graphics2D;

import domain.usecase.entity.Entity;
import domain.usecase.entity.Particle;

/** Particles are small colored squares. */
public class ParticleRenderer implements EntityRenderer {

    private final Camera camera;

    public ParticleRenderer(Camera camera) {
        this.camera = camera;
    }

    @Override
    public void draw(Graphics2D g2, Entity entity) {
        Particle particle = (Particle) entity;
        g2.setColor(new Color(particle.getColor()));
        g2.fillRect(camera.toScreenX(particle.worldX), camera.toScreenY(particle.worldY),
                particle.getSize(), particle.getSize());
    }
}
