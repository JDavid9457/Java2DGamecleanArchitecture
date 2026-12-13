package domain.usecase.entity;

import java.util.Objects;

import domain.model.game.Material;
import domain.model.game.SoundId;
import domain.model.geometry.Direction;
import domain.usecase.GameContext;
import domain.usecase.item.Overheat;
import domain.usecase.text.GameText;
import domain.usecase.tile.InteractiveTile;
import domain.usecase.world.BreakableTiles;
import domain.usecase.world.BreakableTiles.Breakable;
import domain.usecase.world.CollisionChecker;
import domain.usecase.world.TileBreaker;
import domain.usecase.world.TileSpot;

/**
 * What happens when the player and something hit each other: the player
 * hurts monsters, cuts trees and stops projectiles, and monsters and their
 * projectiles hurt the player, unless the shield stops them. The methods that
 * take an index use the one the collision checker returned, and do nothing
 * for {@link CollisionChecker#NO_HIT}.
 */
public class PlayerCombat {

    // How hard a monster that hits the shield is pushed back
    private static final int BLOCK_KNOCK_BACK = 5;
    // A parried monster is pushed harder and stays dazed for two seconds
    private static final int PARRY_KNOCK_BACK = 10;
    private static final int PARRY_STUN_FRAMES = 120;
    private static final int WOOD_CHIPS = 0x41321E; // brown
    private static final int STONE_CHIPS = 0x8C8C96; // grey

    private final GameContext game;
    private final Player player;

    /** @throws NullPointerException if game or player is null */
    public PlayerCombat(GameContext game, Player player) {
        this.game = Objects.requireNonNull(game, "game");
        this.player = Objects.requireNonNull(player, "player");
    }

    /**
     * The player walks into a monster: the same as the monster touching them.
     *
     * @param index slot of the monster on the current map, or NO_HIT
     * @see #takeHit(Entity)
     */
    public void contactMonster(int index) {
        if (index != CollisionChecker.NO_HIT) {
            takeHit(game.world.monstersHere()[index]);
        }
    }

    /**
     * A monster touches the player, or a monster's projectile reaches them.
     * With the shield up and facing it, the hit is blocked: no damage, and a
     * monster is pushed back; with the shield raised just in time it is a
     * parry, and the monster is also left dazed. Otherwise the player is hurt,
     * unless they have just been hurt or the monster is dying or dazed.
     *
     * @param attacker the monster or the projectile, not null
     * @return true if the shield stopped it
     * @throws NullPointerException if attacker is null
     */
    public boolean takeHit(Entity attacker) {
        Objects.requireNonNull(attacker, "attacker");
        if (player.invincible || attacker.dying || attacker.isDazed()) {
            return false;
        }
        if (player.guard().blocks(player.direction, comesFrom(attacker))) {
            block(attacker);
            return true;
        }
        player.events().playSound(SoundId.RECEIVE_DAMAGE);
        player.life().drain(game.combatRules.damage(attacker.attack(), player.defense()));
        player.invincible = true;
        attacker.landedHitOn(player);
        return false;
    }

    // A projectile comes from where it flies from; a monster, from where it stands
    private Direction comesFrom(Entity attacker) {
        if (attacker instanceof Projectile) {
            return attacker.direction.opposite();
        }
        return Direction.toward(attacker.worldX - player.worldX, attacker.worldY - player.worldY);
    }

    // A monster already pushed back is not blocked again until it stops
    private void block(Entity attacker) {
        if (attacker.knockBack) {
            return;
        }
        boolean parry = player.guard().isParryTime();
        player.events().playSound(parry ? SoundId.PARRY : SoundId.BLOCK);
        if (parry) {
            player.events().showMessage(GameText.PARRY);
        }
        if (attacker.type == EntityType.MONSTER) {
            knockBack(attacker, parry ? PARRY_KNOCK_BACK : BLOCK_KNOCK_BACK);
            attacker.stun(parry ? PARRY_STUN_FRAMES : 0);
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
        int damage = game.combatRules.damage(hit.attack(), monster.defense());
        monster.life().drain(damage);
        player.events().showMessage(GameText.DAMAGE_DEALT.formatted(damage));
        monster.invincible = true;
        monster.damageReaction();
        if (monster.life().isEmpty()) {
            kill(monster);
        }
    }

    /**
     * A tree is cut with the right tool: it loses life (more with a stronger
     * tool, like the chainsaw), and turns into what it leaves when it has none.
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
        if (weaponWoodSound() == SoundId.CUT_TREE) {
            tile.playSe();
        } else {
            player.events().playSound(weaponWoodSound());
        }
        tile.life().drain(Math.max(1, player.equipment().weapon().powerAgainst(Material.WOOD)));
        tile.invincible = true;
        player.generateParticle(tile, tile);
        if (tile.life().isEmpty()) {
            tiles[index] = tile.getDestroyedForm();
            treeFell();
        }
    }

    /**
     * A tool hits a map tile: a tree or a rock takes the hit if the weapon
     * in hand works on its material, and breaks after enough hits. Anything
     * else (grass, water, a tile outside the map) is not touched.
     *
     * @param col   column of the tile on the current map
     * @param row   row of the tile on the current map
     * @param swing number of the player's swing: one hit per swing
     */
    public void damageTile(int col, int row, int swing) {
        int map = game.world.currentMap();
        if (!game.tileMap.contains(map, col, row)) {
            return;
        }
        Breakable what = BreakableTiles.of(game.tileMap.tileAt(map, col, row)).orElse(null);
        int power = what == null ? 0 : player.equipment().weapon().powerAgainst(what.material());
        if (power == 0) {
            return;
        }
        TileBreaker.Result result = game.tileBreaker.hit(new TileSpot(map, col, row), what, power, swing);
        if (result != TileBreaker.Result.NOTHING) {
            player.events().playSound(what.material() == Material.WOOD ? weaponWoodSound() : SoundId.BLOCK);
            chipsFrom(col, row, what.material());
        }
        if (result == TileBreaker.Result.BROKEN && what.material() == Material.WOOD) {
            treeFell();
        }
        if (result == TileBreaker.Result.BROKEN && what.stones() > 0) {
            player.addStones(what.stones());
            player.events().showMessage(GameText.STONES_GAINED.formatted(what.stones()));
        }
    }

    // A tool that gets hot (the chainsaw) counts the trees it cuts
    private void treeFell() {
        boolean overheated = player.equipment().weapon().overheat().map(Overheat::treeCut).orElse(false);
        if (overheated) {
            player.events().showMessage(GameText.CHAINSAW_OVERHEATED);
            player.events().playSound(SoundId.BURNING);
        }
    }

    private SoundId weaponWoodSound() {
        return player.equipment().weapon().woodSound();
    }

    // Wood chips or stone splinters fly from the tile
    private void chipsFrom(int col, int row, Material material) {
        int color = material == Material.WOOD ? WOOD_CHIPS : STONE_CHIPS;
        Entity spot = new Entity(game) {
            @Override
            public ParticleStyle getParticleStyle() {
                return ParticleStyle.smallSparks(color);
            }
        };
        spot.worldX = col * game.dimensions.tileSize();
        spot.worldY = row * game.dimensions.tileSize();
        player.generateParticle(spot, spot);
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
        player.events().showMessage(GameText.KILLED.formatted(monster.name()));
        player.events().showMessage(GameText.EXP_GAINED.formatted(monster.exp()));
        player.gainExp(monster.exp());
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
