package domain.usecase.entity;

import domain.usecase.entity.gateway.PlayerSurroundings;
import domain.model.game.SoundId;
import domain.model.geometry.Box;
import domain.model.item.SwingTiming;
import domain.usecase.item.WeaponUseCase;

/** The swing of the weapon in hand, and what it hits on its way. */
class MeleeAttacksUseCase {

    private final PlayerSurroundings game;
    private final PlayerUseCase playerUseCase;
    // Each swing gets a new number: a tree takes one hit per swing
    private int swings;

    /**
     * @param game          the place, not null
     * @param playerUseCase who swings, not null
     */
    MeleeAttacksUseCase(PlayerSurroundings game, PlayerUseCase playerUseCase) {
        this.game = game;
        this.playerUseCase = playerUseCase;
    }

    /** A new swing begins. */
    void start() {
        game.events().playSound(SoundId.SWING_WEAPON);
        playerUseCase.attacking = true;
        swings++;
        playerUseCase.spriteCounter = 0;
    }

    /**
     * One swing of the weapon: it winds up, then hits everything in front of
     * the player until the swing ends. Heavy weapons take longer (see
     * {@link WeaponUseCase#currentTiming()}).
     */
    void update() {
        playerUseCase.spriteCounter++;
        SwingTiming timing = playerUseCase.equipment().weapon().currentTiming();

        if (playerUseCase.spriteCounter <= timing.windUpFrames()) {
            playerUseCase.spriteFrame = EntityUseCase.FIRST_FRAME;
        } else if (playerUseCase.spriteCounter <= timing.endFrame()) {
            playerUseCase.spriteFrame = EntityUseCase.SECOND_FRAME;
            if (playerUseCase.equipment().weapon().hitsUpClose()) {
                hitWithWeapon();
            }
        } else {
            playerUseCase.spriteFrame = EntityUseCase.FIRST_FRAME;
            playerUseCase.spriteCounter = 0;
            playerUseCase.attacking = false;
        }
    }

    // Temporarily moves the player's solid area to where the weapon is and checks what it touches
    private void hitWithWeapon() {
        // From where the player stands, not from where the weapon reaches
        ImpactUseCase impactUseCase = ImpactUseCase.of(playerUseCase, playerUseCase.equipment().weapon().edge());
        int originalX = playerUseCase.worldX();
        int originalY = playerUseCase.worldY();
        Box attackArea = playerUseCase.equipment().weapon().attackArea();

        playerUseCase.moveBy(playerUseCase.direction.dx() * attackArea.width(), playerUseCase.direction
                .dy() * attackArea.height());
        playerUseCase.takeUp(PlayerUseCase.SOLID_AREA.resized(attackArea.width(), attackArea.height()));

        playerUseCase.combat().damageMonster(game.collisionChecker().checkEntity(playerUseCase, game.world().monsters,
                PlayerUseCase::isInTheWay),
                new PlayerCombatUseCase.Hit(playerUseCase.attack, playerUseCase.equipment().weapon().knockBackPower(),
                impactUseCase));
        playerUseCase.combat().damageInteractiveTile(game.collisionChecker().checkEntity(playerUseCase, game
                .world().interactiveTiles));
        playerUseCase.combat().damageProjectile(game.collisionChecker().checkEntity(playerUseCase, game
                .world().projectiles));
        hitTileInFront();

        playerUseCase.moveTo(originalX, originalY);
        playerUseCase.takeUp(PlayerUseCase.SOLID_AREA);
    }

    // The tile at the far edge of the weapon's reach: a tree or a rock right in front of the player
    private void hitTileInFront() {
        Box reach = playerUseCase.solidBoxInWorld();
        int x = reach.x() + reach.width() / 2 + playerUseCase.direction.dx() * (reach.width() / 2);
        int y = reach.y() + reach.height() / 2 + playerUseCase.direction.dy() * (reach.height() / 2);
        int tile = game.dimensions().tileSize();
        playerUseCase.combat().damageTile(Math.floorDiv(x - Math.max(playerUseCase.direction.dx(), 0), tile),
                Math.floorDiv(y - Math.max(playerUseCase.direction.dy(), 0), tile), swings);
    }
}
