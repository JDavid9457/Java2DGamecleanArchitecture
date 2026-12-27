package domain.usecase.monster;

import java.util.List;

import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.geometry.Box;
import domain.usecase.entity.Surroundings;
import domain.usecase.item.AmmoBox;
import domain.usecase.item.Banknote;
import domain.usecase.item.CashBundle;
import domain.usecase.item.Flashlight;
import domain.usecase.item.Medkit;
import domain.usecase.item.Pistol;
import domain.usecase.item.RedPotion;
import domain.usecase.projectile.Bullet;
import domain.usecase.text.GameText;

/**
 * Patrols with a machine gun on its back. When it sees the player it stops,
 * raises the gun and fires bursts of bullets at them for as long as they stay
 * in its sight.
 */
public class Soldier extends Monster {

    /** Bullets in one burst. */
    public static final int BURST = 5;
    /** Frames between two bullets of a burst. */
    public static final int SHOT_FRAMES = 8;
    /** Frames of rest after each burst. */
    public static final int REST_FRAMES = 50;

    private static final String SPRITES = "monster/soldier";
    private static final String AIM_SPRITES = "monster/soldier_aim";
    private static final int AIM_SPRITE_TILES = 2;
    private static final int SPEED = 2;
    private static final int MAX_LIFE = 8;
    private static final int ATTACK = 1;
    private static final int BULLET_ATTACK = 2;
    private static final int DEFENSE = 1;
    private static final int EXP_REWARD = 7;
    private static final Box SOLID_AREA = new Box(10, 16, 28, 30);
    // It sees 7 tiles ahead, hears the player 2 tiles away, and looks for them 3 seconds
    private static final double SIGHT_TILES = 7;
    private static final double HEARING_TILES = 2;
    private static final int SEARCH_FRAMES = 3 * 60;
    // What a soldier may carry; one in four also carries a big pay: $200 to $1000 in $100 wads
    private static final LootTable LOOT = new LootTable()
            .add(4, AmmoBox::new)
            .add(3, Medkit::new)
            .add(3, LootTable.money(Banknote::new, 3, 1, RANDOM))
            .add(2, RedPotion::new)
            .add(1, Flashlight::new)
            .add(1, Pistol::new)
            .jackpot(4, LootTable.money(CashBundle::new, 5, 2, RANDOM));

    private int shotsLeft = BURST;
    private int framesToShot;

    public Soldier(Surroundings game) {
        super(game, new GunnerBrain(SIGHT_TILES, HEARING_TILES, SEARCH_FRAMES));
        name = GameText.SOLDIER;
        defaultSpeed = SPEED;
        speed = defaultSpeed;
        life().resetTo(MAX_LIFE);
        attack = ATTACK;
        defense = DEFENSE;
        exp = EXP_REWARD;
        solidArea = SOLID_AREA;
        useWalkSprites(SPRITES);
        useGunSprites();
    }

    // With the gun raised the barrel reaches into the next tile: up and down two tiles tall, left and right two wide
    private void useGunSprites() {
        attackUp1 = new Sprite(AIM_SPRITES + UP_1, 1, AIM_SPRITE_TILES);
        attackUp2 = new Sprite(AIM_SPRITES + UP_2, 1, AIM_SPRITE_TILES);
        attackDown1 = new Sprite(AIM_SPRITES + DOWN_1, 1, AIM_SPRITE_TILES);
        attackDown2 = new Sprite(AIM_SPRITES + DOWN_2, 1, AIM_SPRITE_TILES);
        attackLeft1 = new Sprite(AIM_SPRITES + LEFT_1, AIM_SPRITE_TILES, 1);
        attackLeft2 = new Sprite(AIM_SPRITES + LEFT_2, AIM_SPRITE_TILES, 1);
        attackRight1 = new Sprite(AIM_SPRITES + RIGHT_1, AIM_SPRITE_TILES, 1);
        attackRight2 = new Sprite(AIM_SPRITES + RIGHT_2, AIM_SPRITE_TILES, 1);
    }

    /** Stands still with the gun raised, facing the player, and fires its bursts. */
    @Override
    public void aimAtPlayer() {
        facePlayer();
        holdStill();
        attacking = true;
        if (framesToShot > 0) {
            framesToShot--;
            return;
        }
        fireProjectile(new Bullet(game, BULLET_ATTACK, 0));
        events().playSound(SoundId.GUNSHOT);
        shotsLeft--;
        framesToShot = shotsLeft > 0 ? SHOT_FRAMES : REST_FRAMES;
        if (shotsLeft == 0) {
            shotsLeft = BURST;
        }
    }

    // The gun goes back; the next time it sees the player it fires at once
    @Override
    public void lowerWeapon() {
        attacking = false;
        shotsLeft = BURST;
        framesToShot = 0;
    }

    @Override
    public void dropLoot() {
        dropFrom(LOOT);
    }

    @Override
    protected List<String> battleCries() {
        return GameText.SOLDIER_LINES;
    }
}
