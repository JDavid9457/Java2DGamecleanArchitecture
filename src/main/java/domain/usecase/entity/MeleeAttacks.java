package domain.usecase.entity;

import domain.contracts.PlayerSurroundings;
import domain.model.game.SoundId;
import domain.model.geometry.Box;
import domain.model.item.SwingTiming;
import domain.usecase.item.Weapon;

/** The swing of the weapon in hand, and what it hits on its way. */
class MeleeAttacks {

    private final PlayerSurroundings game;
    private final Player player;
    // Each swing gets a new number: a tree takes one hit per swing
    private int swings;

    /**
     * @param game   the place, not null
     * @param player who swings, not null
     */
    MeleeAttacks(PlayerSurroundings game, Player player) {
        this.game = game;
        this.player = player;
    }

    /** A new swing begins. */
    void start() {
        game.events().playSound(SoundId.SWING_WEAPON);
        player.attacking = true;
        swings++;
        player.spriteCounter = 0;
    }

    /**
     * One swing of the weapon: it winds up, then hits everything in front of
     * the player until the swing ends. Heavy weapons take longer (see
     * {@link Weapon#currentTiming()}).
     */
    void update() {
        player.spriteCounter++;
        SwingTiming timing = player.equipment().weapon().currentTiming();

        if (player.spriteCounter <= timing.windUpFrames()) {
            player.spriteFrame = Entity.FIRST_FRAME;
        } else if (player.spriteCounter <= timing.endFrame()) {
            player.spriteFrame = Entity.SECOND_FRAME;
            if (player.equipment().weapon().hitsUpClose()) {
                hitWithWeapon();
            }
        } else {
            player.spriteFrame = Entity.FIRST_FRAME;
            player.spriteCounter = 0;
            player.attacking = false;
        }
    }

    // Temporarily moves the player's solid area to where the weapon is and checks what it touches
    private void hitWithWeapon() {
        // From where the player stands, not from where the weapon reaches
        Impact impact = Impact.of(player, player.equipment().weapon().edge());
        int originalX = player.worldX();
        int originalY = player.worldY();
        Box attackArea = player.equipment().weapon().attackArea();

        player.moveBy(player.direction.dx() * attackArea.width(), player.direction.dy() * attackArea.height());
        player.takeUp(Player.SOLID_AREA.resized(attackArea.width(), attackArea.height()));

        player.combat().damageMonster(game.collisionChecker().checkEntity(player, game.world().monsters, Player::isInTheWay),
                new PlayerCombat.Hit(player.attack, player.equipment().weapon().knockBackPower(), impact));
        player.combat().damageInteractiveTile(game.collisionChecker().checkEntity(player, game.world().interactiveTiles));
        player.combat().damageProjectile(game.collisionChecker().checkEntity(player, game.world().projectiles));
        hitTileInFront();

        player.moveTo(originalX, originalY);
        player.takeUp(Player.SOLID_AREA);
    }

    // The tile at the far edge of the weapon's reach: a tree or a rock right in front of the player
    private void hitTileInFront() {
        Box reach = player.solidBoxInWorld();
        int x = reach.x() + reach.width() / 2 + player.direction.dx() * (reach.width() / 2);
        int y = reach.y() + reach.height() / 2 + player.direction.dy() * (reach.height() / 2);
        int tile = game.dimensions().tileSize();
        player.combat().damageTile(Math.floorDiv(x - Math.max(player.direction.dx(), 0), tile),
                Math.floorDiv(y - Math.max(player.direction.dy(), 0), tile), swings);
    }
}
