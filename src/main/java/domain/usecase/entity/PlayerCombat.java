package domain.usecase.entity;

import java.util.Objects;

import domain.model.game.SoundId;
import domain.usecase.GameContext;
import domain.usecase.text.GameText;
import domain.usecase.tile.InteractiveTile;
import domain.usecase.world.CollisionChecker;

/**
 * What happens when the player and something hit each other: the player
 * hurts monsters, cuts trees and stops projectiles, and monsters hurt the
 * player. Every method takes the index the collision checker returned, and
 * does nothing for {@link CollisionChecker#NO_HIT}.
 */
public class PlayerCombat {

    private final GameContext game;
    private final Player player;

    /** @throws NullPointerException if game or player is null */
    public PlayerCombat(GameContext game, Player player) {
        this.game = Objects.requireNonNull(game, "game");
        this.player = Objects.requireNonNull(player, "player");
    }

    /**
     * A monster touching the player hurts them, unless the player has just
     * been hurt or the monster is dying.
     *
     * @param index slot of the monster on the current map, or NO_HIT
     */
    public void contactMonster(int index) {
        if (index == CollisionChecker.NO_HIT) {
            return;
        }
        Entity monster = game.world.monstersHere()[index];
        if (!player.invincible && !monster.dying) {
            player.events().playSound(SoundId.RECEIVE_DAMAGE);
            player.life().drain(game.combatRules.damage(monster.attack, player.defense));
            player.invincible = true;
        }
    }

    /**
     * Hurts a monster (with the weapon or a projectile). It is pushed back if
     * the hit has knock-back, and gives its experience when it dies.
     *
     * @param index slot of the monster on the current map, or NO_HIT
     * @param hit   strength and push of the hit
     */
    public void damageMonster(int index, Hit hit) {
        if (index == CollisionChecker.NO_HIT) {
            return;
        }
        Entity monster = game.world.monstersHere()[index];
        if (monster.invincible) {
            return;
        }
        player.events().playSound(SoundId.HIT_MONSTER);
        if (hit.knockBackPower() > 0) {
            knockBack(monster, hit.knockBackPower());
        }
        int damage = game.combatRules.damage(hit.attack(), monster.defense);
        monster.life().drain(damage);
        player.events().showMessage(GameText.DAMAGE_DEALT.formatted(damage));
        monster.invincible = true;
        monster.damageReaction();
        if (monster.life().isEmpty()) {
            kill(monster);
        }
    }

    /**
     * A tree is cut with the right tool: it loses life, and turns into what
     * it leaves when it has none.
     *
     * @param index slot of the tile on the current map, or NO_HIT
     */
    public void damageInteractiveTile(int index) {
        if (index == CollisionChecker.NO_HIT) {
            return;
        }
        InteractiveTile[] tiles = game.world.interactiveTilesHere();
        InteractiveTile tile = tiles[index];
        if (!tile.destructible || !tile.isCorrectItem(player) || tile.invincible) {
            return;
        }
        tile.playSe();
        tile.life().drain(1);
        tile.invincible = true;
        player.generateParticle(tile, tile);
        if (tile.life().isEmpty()) {
            tiles[index] = tile.getDestroyedForm();
        }
    }

    /**
     * The weapon stops a monster's projectile.
     *
     * @param index slot of the projectile on the current map, or NO_HIT
     */
    public void damageProjectile(int index) {
        if (index != CollisionChecker.NO_HIT) {
            Entity projectile = game.world.projectilesHere()[index];
            projectile.alive = false;
            player.generateParticle(projectile, projectile);
        }
    }

    // Pushed in the direction the player faces, faster for a moment
    private void knockBack(Entity entity, int knockBackPower) {
        entity.direction = player.direction;
        entity.speed += knockBackPower;
        entity.knockBack = true;
    }

    private void kill(Entity monster) {
        monster.dying = true;
        player.events().showMessage(GameText.KILLED.formatted(monster.name));
        player.events().showMessage(GameText.EXP_GAINED.formatted(monster.exp));
        player.exp += monster.exp;
        player.checkLevelUp();
    }

    /**
     * How hard a hit is.
     *
     * @param attack         attack power of the weapon or projectile, &gt;= 0
     * @param knockBackPower how far the monster is pushed; 0 for no push
     */
    public record Hit(int attack, int knockBackPower) {
    }
}
