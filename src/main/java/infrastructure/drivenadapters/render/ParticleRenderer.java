package infrastructure.drivenadapters.render;

import java.awt.Color;
import java.awt.Graphics2D;

import domain.usecase.entity.ParticleUseCase;

/** Particles are small colored squares. */
public class ParticleRenderer implements EntityRenderer<ParticleUseCase> {

    private final Camera camera;

    public ParticleRenderer(Camera camera) {
        this.camera = camera;
    }

    @Override
    public void draw(Graphics2D g2, ParticleUseCase particleUseCase) {
        g2.setColor(new Color(particleUseCase.getColor()));
        g2.fillRect(camera.toScreenX(particleUseCase.worldX()), camera.toScreenY(particleUseCase.worldY()),
                particleUseCase.getSize(), particleUseCase.getSize());
    }
}
