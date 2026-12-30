package infrastructure.drivenadapters.render;

import java.awt.Graphics2D;

import domain.usecase.item.ItemUseCase;

/** Draws the items lying on the map: a single picture. */
public class ItemRenderer implements EntityRenderer<ItemUseCase> {

    private final Camera camera;
    private final SpriteRepository sprites;

    /**
     * @param camera  where the player looks, not null
     * @param sprites the images, not null
     */
    public ItemRenderer(Camera camera, SpriteRepository sprites) {
        this.camera = camera;
        this.sprites = sprites;
    }

    @Override
    public void draw(Graphics2D g2, ItemUseCase itemUseCase) {
        if (camera.isVisible(itemUseCase)) {
            g2.drawImage(sprites.image(itemUseCase.image()), camera.toScreenX(itemUseCase.worldX()), camera
                    .toScreenY(itemUseCase.worldY()), null);
        }
    }
}
