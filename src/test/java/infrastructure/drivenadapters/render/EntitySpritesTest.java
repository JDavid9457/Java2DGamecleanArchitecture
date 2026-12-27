package infrastructure.drivenadapters.render;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.usecase.FakePorts;
import domain.usecase.entity.Entity;
import domain.usecase.entity.Merchant;
import domain.usecase.entity.OldMan;
import domain.usecase.entity.Surroundings;
import domain.usecase.item.Heart;
import domain.usecase.item.ItemCatalog;
import domain.usecase.item.ManaCrystal;
import domain.usecase.monster.Bandit;
import domain.usecase.monster.GreenSlime;
import domain.usecase.monster.Robot;
import domain.usecase.monster.Soldier;
import domain.usecase.monster.Zombie;
import domain.usecase.projectile.Bottle;
import domain.usecase.projectile.Fireball;
import domain.usecase.projectile.Laser;
import domain.usecase.projectile.Rock;
import domain.usecase.projectile.Stone;

/**
 * Every item, NPC and monster can be created without a game window, and
 * every image it names exists in the resources.
 */
class EntitySpritesTest {

    private final SpriteRepository sprites = new SpriteRepository(48);

    static Stream<Function<Surroundings, Entity>> entities() {
        return Stream.of(Fireball::new, Rock::new, Stone::new, Bottle::new, Laser::new, Merchant::new, OldMan::new,
                GreenSlime::new, Zombie::new, Robot::new, Bandit::new, Soldier::new);
    }

    @ParameterizedTest
    @MethodSource("entities")
    void everySpriteOfTheEntityExists(Function<Surroundings, Entity> create) throws IllegalAccessException {
        Entity entity = create.apply(FakePorts.game(new GameDimensions(48, new GridSize(20, 12))));
        List<Sprite> declared = spritesOf(entity);

        assertFalse(declared.isEmpty(), entity.getClass().getSimpleName() + " has no sprite");
        for (Sprite sprite : declared) {
            assertExists(sprite);
        }
    }

    @ParameterizedTest
    @EnumSource(ItemId.class)
    void theImageOfEveryItemExists(ItemId id) {
        assertExists(new ItemCatalog(new FakePorts.Events()).create(id).image());
    }

    @Test
    void theImagesOfTheLifeAndManaBarsExist() {
        Stream.of(Heart.FULL, Heart.HALF, Heart.BLANK, ManaCrystal.FULL, ManaCrystal.BLANK).forEach(this::assertExists);
    }

    private void assertExists(Sprite sprite) {
        assertNotNull(assertDoesNotThrow(() -> sprites.image(sprite), sprite.name()));
    }

    private static List<Sprite> spritesOf(Entity entity) throws IllegalAccessException {
        List<Sprite> result = new ArrayList<>();
        for (Field field : Entity.class.getFields()) {
            if (field.getType() == Sprite.class && field.get(entity) != null) {
                result.add((Sprite) field.get(entity));
            }
        }
        return result;
    }
}
