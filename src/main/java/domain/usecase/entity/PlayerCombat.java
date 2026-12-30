package domain.usecase.entity;

import java.util.Objects;

import domain.contracts.PlayerSurroundings;
import domain.model.entity.EntityType;
import domain.model.entity.ParticleStyle;
import domain.model.game.Material;
import domain.model.game.SoundId;
import domain.model.geometry.Direction;
import domain.model.map.TileSpot;
import domain.model.text.GameText;
import domain.usecase.item.BulletproofVest;
import domain.usecase.item.Item;
import domain.usecase.item.ItemBag;
import domain.usecase.item.Overheat;
import domain.usecase.item.Wood;
import domain.usecase.map.BreakableTiles;
import domain.usecase.map.BreakableTiles.Breakable;
import domain.usecase.map.TileBreaker;
import domain.usecase.tile.InteractiveTile;
import domain.usecase.world.CollisionChecker;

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

    private final PlayerSurroundings game;
    private final Player player;

    /** @throws NullPointerException if game or player is null */
    public PlayerCombat(PlayerSurroundings game, Player player) {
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
            takeHit(game.world().monstersHere()[index]);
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
        boolean harmless = attacker.isDying() || attacker.isDazed() || !attacker.isHostile()
                || !attacker.hurtsWhoeverItTouches();
        // Inside the truck only what is fired reaches them
        boolean outOfReach = player.isDriving() && !(attacker instanceof Projectile);
        if (player.isInvincible() || harmless || outOfReach) {
            return false;
        }
        if (player.guard().blocks(player.direction(), comesFrom(attacker))) {
            block(attacker);
            return true;
        }
        if (attacker instanceof Projectile && player.equipment().vest().isPresent()) {
            player.equipment().vest().ifPresent(this::stopWithVest);
            return true;
        }
        player.events().playSound(SoundId.RECEIVE_DAMAGE);
        player.life().drain(game.combatRules().damageToPlayer(attacker.attack(), player.defense()));
        player.becomeInvincible();
        attacker.landedHitOn(player);
        return false;
    }

    /**
     * The player stands in the fire: nothing stops it, but it does not burn them again at once.
     *
     * @param damage life points, &gt;= 0
     */
    public void burn(int damage) {
        if (player.isInvincible()) {
            return;
        }
        player.events().playSound(SoundId.RECEIVE_DAMAGE);
        player.life().drain(damage);
        player.becomeInvincible();
    }

    // The vest takes the shot; a torn one leaves the inventory, and a spare one takes its place
    private void stopWithVest(BulletproofVest vest) {
        player.events().playSound(SoundId.BLOCK);
        player.becomeInvincible();
        if (!vest.stopShot()) {
            return;
        }
        boolean spare = vest.amount() > 1;
        ItemBag.takeOne(player.inventory(), vest);
        if (spare) {
            vest.setShotsLeft(BulletproofVest.SHOTS);
        } else {
            player.equipment().wear(vest);
        }
        player.events().showMessage(spare ? GameText.VEST_REPLACED.text() : GameText.VEST_TORN.text());
    }

    // A projectile comes from where it flies from; a monster, from where it stands
    private Direction comesFrom(Entity attacker) {
        if (attacker instanceof Projectile) {
            return attacker.direction().opposite();
        }
        return Direction.toward(attacker.worldX() - player.worldX(), attacker.worldY() - player.worldY());
    }

    // A monster already pushed back is not blocked again until it stops
    private void block(Entity attacker) {
        if (attacker.isPushedBack()) {
            return;
        }
        boolean parry = player.guard().isParryTime();
        player.events().playSound(parry ? SoundId.PARRY : SoundId.BLOCK);
        if (parry) {
            player.events().showMessage(GameText.PARRY.text());
        }
        if (attacker.type() == EntityType.MONSTER) {
            attacker.pushBack(player.direction(), parry ? PARRY_KNOCK_BACK : BLOCK_KNOCK_BACK);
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
        Entity monster = game.world().monstersHere()[index];
        if (monster.isInvincible() || monster.isDying()) {
            return;
        }
        player.events().playSound(SoundId.HIT_MONSTER);
        // Before it is pushed: the push turns it round
        monster.struck(hit.impact(), hit.attack());
        if (hit.knockBackPower() > 0) {
            monster.pushBack(player.direction(), hit.knockBackPower());
        }
        int damage = game.combatRules().damage(hit.attack(), monster.defense());
        monster.life().drain(damage);
        player.events().showMessage(GameText.DAMAGE_DEALT.formatted(damage));
        monster.becomeInvincible();
        monster.damageReaction();
        endIfNoLifeLeft(monster);
    }

    /**
     * An enemy hits a robot that is on the player's side: it is hurt, and can
     * lose parts, like any monster; but nobody gains anything if it breaks.
     *
     * @param ally not null
     * @param hit  strength of the hit and which way it comes, not null
     */
    public void hurtAlly(Entity ally, Hit hit) {
        if (ally.isInvincible() || ally.isDying()) {
            return;
        }
        player.events().playSound(SoundId.HIT_MONSTER);
        ally.struck(hit.impact(), hit.attack());
        ally.life().drain(Math.max(1, game.combatRules().damage(hit.attack(), ally.defense())));
        ally.becomeInvincible();
        endIfNoLifeLeft(ally);
    }

    private void endIfNoLifeLeft(Entity monster) {
        if (!monster.life().isEmpty()) {
            return;
        }
        if (monster.isOnPlayersSide()) {
            monster.startDying();
            player.events().showMessage(GameText.ALLY_DESTROYED.text());
        } else {
            defeat(monster);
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
        InteractiveTile[] tiles = game.world().interactiveTilesHere();
        InteractiveTile tile = tiles[index];
        if (!tile.isDestructible() || !tile.isCorrectItem(player) || tile.isInvincible()) {
            return;
        }
        boolean wood = tile.material() == Material.WOOD;
        if (wood && weaponWoodSound() != SoundId.CUT_TREE) {
            player.events().playSound(weaponWoodSound());
        } else {
            tile.playSe();
        }
        tile.life().drain(Math.max(1, player.equipment().weapon().powerAgainst(tile.material())));
        tile.becomeInvincible();
        player.generateParticle(tile, tile);
        if (tile.life().isEmpty()) {
            tiles[index] = tile.getDestroyedForm();
            tile.broken();
            if (wood) {
                treeFell();
            }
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
        int map = game.world().currentMap();
        if (!game.tileMap().contains(map, col, row)) {
            return;
        }
        Breakable what = BreakableTiles.of(game.tileMap().tileAt(map, col, row)).orElse(null);
        int power = what == null ? 0 : player.equipment().weapon().powerAgainst(what.material());
        if (power == 0) {
            return;
        }
        TileBreaker.Result result = game.tileBreaker().hit(new TileSpot(map, col, row), what, power, swing);
        if (result != TileBreaker.Result.NOTHING) {
            player.events().playSound(what.material() == Material.WOOD ? weaponWoodSound() : SoundId.BLOCK);
            chipsFrom(col, row, what.material());
        }
        if (result == TileBreaker.Result.BROKEN && what.material() == Material.WOOD) {
            treeFell();
        }
        if (result == TileBreaker.Result.BROKEN && what.stones() > 0) {
            player.belongings().addStones(what.stones());
            player.events().showMessage(GameText.STONES_GAINED.formatted(what.stones()));
        }
    }

    // A tool that gets hot (the chainsaw) counts the trees it cuts
    private void treeFell() {
        keepTheWood();
        boolean overheated = player.equipment().weapon().overheat().map(Overheat::treeCut).orElse(false);
        if (overheated) {
            player.events().showMessage(GameText.CHAINSAW_OVERHEATED.text());
            player.events().playSound(SoundId.BURNING);
        }
    }

    // With a full bag, it stays there
    private void keepTheWood() {
        Item wood = new Wood(player.events());
        if (ItemBag.hasRoomFor(player.inventory(), wood)) {
            ItemBag.store(player.inventory(), wood);
            player.events().showMessage(GameText.GOT_ITEM.formatted(wood.name()));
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
        spot.moveTo(col * game.dimensions().tileSize(), row * game.dimensions().tileSize());
        player.generateParticle(spot, spot);
    }

    /**
     * The weapon stops a monster's projectile.
     *
     * @param index slot of the projectile on the current map, or NO_HIT
     */
    public void damageProjectile(int index) {
        if (index != CollisionChecker.NO_HIT) {
            Entity projectile = game.world().projectilesHere()[index];
            projectile.vanish();
            player.generateParticle(projectile, projectile);
        }
    }

    /**
     * A monster has lost: it begins to die and the player gains its experience.
     *
     * @param monster not null, not dying yet
     */
    public void defeat(Entity monster) {
        monster.startDying();
        player.events().showMessage(GameText.KILLED.formatted(monster.name()));
        player.events().showMessage(GameText.EXP_GAINED.formatted(monster.exp()));
        player.growth().gainExp(monster.exp());
    }

    /**
     * How hard a hit is and which way it comes.
     *
     * @param attack         attack power of the weapon or projectile, &gt;= 0
     * @param knockBackPower how far the monster is pushed; 0 for no push
     * @param impact         which way it comes, not null
     */
    public record Hit(int attack, int knockBackPower, Impact impact) {
    }
}
