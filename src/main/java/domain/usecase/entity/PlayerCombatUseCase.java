package domain.usecase.entity;

import java.util.Objects;

import domain.usecase.entity.gateway.PlayerSurroundings;
import domain.model.entity.EntityType;
import domain.model.entity.ParticleStyle;
import domain.model.game.Material;
import domain.model.game.SoundId;
import domain.model.geometry.Direction;
import domain.model.map.TileSpot;
import domain.model.text.GameText;
import domain.usecase.item.BulletproofVestUseCase;
import domain.usecase.item.ItemBagUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.item.OverheatUseCase;
import domain.usecase.item.WoodUseCase;
import domain.usecase.map.BreakableTilesUseCase.Breakable;
import domain.usecase.map.BreakableTilesUseCase;
import domain.usecase.map.TileBreakerUseCase;
import domain.usecase.tile.InteractiveTileUseCase;
import domain.usecase.world.CollisionCheckerUseCase;

/**
 * What happens when the player and something hit each other: the player
 * hurts monsters, cuts trees and stops projectiles, and monsters and their
 * projectiles hurt the player, unless the shield stops them. The methods that
 * take an index use the one the collision checker returned, and do nothing
 * for {@link CollisionCheckerUseCase#NO_HIT}.
 */
public class PlayerCombatUseCase {

    // How hard a monster that hits the shield is pushed back
    private static final int BLOCK_KNOCK_BACK = 5;
    // A parried monster is pushed harder and stays dazed for two seconds
    private static final int PARRY_KNOCK_BACK = 10;
    private static final int PARRY_STUN_FRAMES = 120;
    private static final int WOOD_CHIPS = 0x41321E; // brown
    private static final int STONE_CHIPS = 0x8C8C96; // grey

    private final PlayerSurroundings game;
    private final PlayerUseCase playerUseCase;
    private final TreeBlastUseCase treeBlastUseCase;

    /** @throws NullPointerException if game or player is null */
    public PlayerCombatUseCase(PlayerSurroundings game, PlayerUseCase playerUseCase) {
        this.game = Objects.requireNonNull(game, "game");
        this.playerUseCase = Objects.requireNonNull(playerUseCase, "player");
        this.treeBlastUseCase = new TreeBlastUseCase(game);
    }

    /**
     * The player walks into a monster: the same as the monster touching them.
     *
     * @param index slot of the monster on the current map, or NO_HIT
     * @see #takeHit(Entity)
     */
    public void contactMonster(int index) {
        if (index != CollisionCheckerUseCase.NO_HIT) {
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
    public boolean takeHit(EntityUseCase attacker) {
        Objects.requireNonNull(attacker, "attacker");
        boolean harmless = attacker.isDying() || attacker.isDazed() || !attacker.isHostile()
                || !attacker.hurtsWhoeverItTouches();
        // Inside the truck only what is fired reaches them
        boolean outOfReach = playerUseCase.isDriving() && !(attacker instanceof ProjectileUseCase);
        if (playerUseCase.isInvincible() || harmless || outOfReach) {
            return false;
        }
        if (playerUseCase.guard().blocks(playerUseCase.direction(), comesFrom(attacker))) {
            block(attacker);
            return true;
        }
        if (attacker instanceof ProjectileUseCase && playerUseCase.equipment().vest().isPresent()) {
            playerUseCase.equipment().vest().ifPresent(this::stopWithVest);
            return true;
        }
        playerUseCase.events().playSound(SoundId.RECEIVE_DAMAGE);
        playerUseCase.life().drain(game.combatRules().damageToPlayer(strengthOf(attacker), playerUseCase
                .defense()));
        playerUseCase.becomeInvincible();
        attacker.landedHitOn(playerUseCase);
        return false;
    }

    // Enemies keep up with the player's level; what the player themself threw does not
    private int strengthOf(EntityUseCase attacker) {
        return attacker.isOnPlayersSide() ? attacker.attack()
                : game.difficultyRules().attackAt(attacker.attack(), playerUseCase.growth().level());
    }

    /**
     * How hard something hits that does not depend on the player's strength: it grows as the enemies do.
     *
     * @param force at level 1, &gt;= 0
     * @return at the player's level
     */
    public int forceNow(int force) {
        return game.difficultyRules().forceAt(force, playerUseCase.growth().level());
    }

    /**
     * The player stands in the fire: nothing stops it, but it does not burn them again at once.
     *
     * @param damage life points, &gt;= 0
     */
    public void burn(int damage) {
        if (playerUseCase.isInvincible()) {
            return;
        }
        playerUseCase.events().playSound(SoundId.RECEIVE_DAMAGE);
        playerUseCase.life().drain(damage);
        playerUseCase.becomeInvincible();
    }

    // The vest takes the shot; a torn one leaves the inventory, and a spare one takes its place
    private void stopWithVest(BulletproofVestUseCase vest) {
        playerUseCase.events().playSound(SoundId.BLOCK);
        playerUseCase.becomeInvincible();
        if (!vest.stopShot()) {
            return;
        }
        boolean spare = vest.amount() > 1;
        ItemBagUseCase.takeOne(playerUseCase.inventory(), vest);
        if (spare) {
            vest.setShotsLeft(BulletproofVestUseCase.SHOTS);
        } else {
            playerUseCase.equipment().wear(vest);
        }
        playerUseCase.events().showMessage(spare ? GameText.VEST_REPLACED.text() : GameText.VEST_TORN.text());
    }

    // A projectile comes from where it flies from; a monster, from where it stands
    private Direction comesFrom(EntityUseCase attacker) {
        if (attacker instanceof ProjectileUseCase) {
            return attacker.direction().opposite();
        }
        return Direction.toward(attacker.worldX() - playerUseCase.worldX(), attacker.worldY() - playerUseCase.worldY());
    }

    // A monster already pushed back is not blocked again until it stops
    private void block(EntityUseCase attacker) {
        if (attacker.isPushedBack()) {
            return;
        }
        boolean parry = playerUseCase.guard().isParryTime();
        playerUseCase.events().playSound(parry ? SoundId.PARRY : SoundId.BLOCK);
        if (parry) {
            playerUseCase.events().showMessage(GameText.PARRY.text());
        }
        if (attacker.type() == EntityType.MONSTER) {
            attacker.pushBack(playerUseCase.direction(), parry ? PARRY_KNOCK_BACK : BLOCK_KNOCK_BACK);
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
        if (index == CollisionCheckerUseCase.NO_HIT) {
            return;
        }
        EntityUseCase monster = game.world().monstersHere()[index];
        if (monster.isInvincible() || monster.isDying()) {
            return;
        }
        monster.emitSound(SoundId.HIT_MONSTER);
        // Before it is pushed: the push turns it round
        monster.struck(hit.impact(), hit.attack());
        if (hit.knockBackPower() > 0) {
            monster.pushBack(playerUseCase.direction(), hit.knockBackPower());
        }
        int damage = game.combatRules().damage(hit.attack(), monster.defense());
        monster.life().drain(damage);
        playerUseCase.events().showMessage(GameText.DAMAGE_DEALT.formatted(damage));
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
    public void hurtAlly(EntityUseCase ally, Hit hit) {
        if (ally.isInvincible() || ally.isDying()) {
            return;
        }
        ally.emitSound(SoundId.HIT_MONSTER);
        ally.struck(hit.impact(), hit.attack());
        ally.life().drain(Math.max(1, game.combatRules().damage(hit.attack(), ally.defense())));
        ally.becomeInvincible();
        endIfNoLifeLeft(ally);
    }

    private void endIfNoLifeLeft(EntityUseCase monster) {
        if (!monster.life().isEmpty()) {
            return;
        }
        if (monster.isOnPlayersSide()) {
            monster.startDying();
            playerUseCase.events().showMessage(GameText.ALLY_DESTROYED.text());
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
        if (index == CollisionCheckerUseCase.NO_HIT) {
            return;
        }
        InteractiveTileUseCase[] tiles = game.world().interactiveTilesHere();
        InteractiveTileUseCase tile = tiles[index];
        if (!tile.isDestructible() || !tile.isCorrectItem(playerUseCase) || tile.isInvincible()) {
            return;
        }
        boolean wood = tile.material() == Material.WOOD;
        if (wood && weaponWoodSound() != SoundId.CUT_TREE) {
            playerUseCase.events().playSound(weaponWoodSound());
        } else {
            tile.playSe();
        }
        tile.life().drain(Math.max(1, playerUseCase.equipment().weapon().powerAgainst(tile.material())));
        tile.becomeInvincible();
        playerUseCase.generateParticle(tile, tile);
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
        Breakable what = BreakableTilesUseCase.of(game.tileMap().tileAt(map, col, row)).orElse(null);
        int power = what == null ? 0 : playerUseCase.equipment().weapon().powerAgainst(what.material());
        if (power == 0) {
            return;
        }
        TileBreakerUseCase.Result result = game.tileBreaker().hit(new TileSpot(map, col, row), what, power, swing);
        if (result != TileBreakerUseCase.Result.NOTHING) {
            playerUseCase.events().playSound(what.material() == Material.WOOD ? weaponWoodSound() : SoundId.BLOCK);
            chipsFrom(col, row, what.material());
        }
        if (result == TileBreakerUseCase.Result.BROKEN && what.material() == Material.WOOD) {
            treeFell();
        }
        if (result == TileBreakerUseCase.Result.BROKEN && what.stones() > 0) {
            playerUseCase.belongings().addStones(what.stones());
            playerUseCase.events().showMessage(GameText.STONES_GAINED.formatted(what.stones()));
        }
    }

    /**
     * A grenade or an explosive round of the player goes off: the trees around fall.
     *
     * @param origin what blows up, not null
     */
    public void blastTrees(EntityUseCase origin) {
        treeBlastUseCase.around(origin);
    }

    // A tool that gets hot (the chainsaw) counts the trees it cuts
    private void treeFell() {
        keepTheWood();
        boolean overheated = playerUseCase.equipment().weapon().overheat().map(OverheatUseCase::treeCut).orElse(false);
        if (overheated) {
            playerUseCase.events().showMessage(GameText.CHAINSAW_OVERHEATED.text());
            playerUseCase.events().playSound(SoundId.BURNING);
        }
    }

    // With a full bag, it stays there
    private void keepTheWood() {
        ItemUseCase wood = new WoodUseCase(playerUseCase.events());
        if (ItemBagUseCase.hasRoomFor(playerUseCase.inventory(), wood)) {
            ItemBagUseCase.store(playerUseCase.inventory(), wood);
            playerUseCase.events().showMessage(GameText.GOT_ITEM.formatted(wood.name()));
        }
    }

    private SoundId weaponWoodSound() {
        return playerUseCase.equipment().weapon().woodSound();
    }

    // Wood chips or stone splinters fly from the tile
    private void chipsFrom(int col, int row, Material material) {
        int color = material == Material.WOOD ? WOOD_CHIPS : STONE_CHIPS;
        EntityUseCase spot = new EntityUseCase(game) {
            @Override
            public ParticleStyle getParticleStyle() {
                return ParticleStyle.smallSparks(color);
            }
        };
        spot.moveTo(col * game.dimensions().tileSize(), row * game.dimensions().tileSize());
        playerUseCase.generateParticle(spot, spot);
    }

    /**
     * The weapon stops a monster's projectile.
     *
     * @param index slot of the projectile on the current map, or NO_HIT
     */
    public void damageProjectile(int index) {
        if (index != CollisionCheckerUseCase.NO_HIT) {
            EntityUseCase projectile = game.world().projectilesHere()[index];
            projectile.vanish();
            playerUseCase.generateParticle(projectile, projectile);
        }
    }

    /**
     * A monster has lost: it begins to die and the player gains its experience.
     *
     * @param monster not null, not dying yet
     */
    public void defeat(EntityUseCase monster) {
        monster.startDying();
        int exp = game.difficultyRules().expAt(monster.exp(), playerUseCase.growth().level());
        playerUseCase.events().showMessage(GameText.KILLED.formatted(monster.name()));
        playerUseCase.events().showMessage(GameText.EXP_GAINED.formatted(exp));
        playerUseCase.growth().gainExp(exp);
    }

    /**
     * How hard a hit is and which way it comes.
     *
     * @param attack         attack power of the weapon or projectile, &gt;= 0
     * @param knockBackPower how far the monster is pushed; 0 for no push
     * @param impact         which way it comes, not null
     */
    public record Hit(int attack, int knockBackPower, ImpactUseCase impact) {
    }
}
