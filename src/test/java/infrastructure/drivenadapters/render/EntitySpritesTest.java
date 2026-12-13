package infrastructure.drivenadapters.render;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

import domain.model.game.Sprite;
import domain.usecase.GameContext;
import domain.usecase.entity.Entity;
import domain.usecase.entity.Merchant;
import domain.usecase.entity.OldMan;
import domain.usecase.item.Axe;
import domain.usecase.item.BluePotion;
import domain.usecase.item.BlueShield;
import domain.usecase.item.Boots;
import domain.usecase.item.BronzeCoin;
import domain.usecase.item.Chest;
import domain.usecase.item.Door;
import domain.usecase.item.Heart;
import domain.usecase.item.Medkit;
import domain.usecase.item.Key;
import domain.usecase.item.ManaCrystal;
import domain.usecase.item.NormalSword;
import domain.usecase.item.RedPotion;
import domain.usecase.item.WoodShield;
import domain.usecase.monster.GreenSlime;
import domain.usecase.projectile.Fireball;
import domain.usecase.projectile.Rock;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Every item, NPC and monster can be created without a game window, and
 * every image it names exists in the resources.
 */
class EntitySpritesTest {

    private final SpriteRepository sprites = new SpriteRepository(48);

    static Stream<Function<GameContext, Entity>> entities() {
        return Stream.of(Axe::new, BluePotion::new, BlueShield::new, Boots::new, BronzeCoin::new, Chest::new, Door::new,
                Fireball::new, Heart::new, Medkit::new, Key::new, ManaCrystal::new, NormalSword::new, RedPotion::new,
                Rock::new, WoodShield::new, Merchant::new, OldMan::new, GreenSlime::new);
    }

    @ParameterizedTest
    @MethodSource("entities")
    void everySpriteOfTheEntityExists(Function<GameContext, Entity> create) throws IllegalAccessException {
        Entity entity = create.apply(null);
        List<Sprite> declared = spritesOf(entity);

        assertFalse(declared.isEmpty(), entity.getClass().getSimpleName() + " has no sprite");
        for (Sprite sprite : declared) {
            assertNotNull(assertDoesNotThrow(() -> sprites.image(sprite), sprite.name()));
        }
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
