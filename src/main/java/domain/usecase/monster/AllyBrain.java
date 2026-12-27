package domain.usecase.monster;

import java.util.Optional;

import domain.usecase.entity.Entity;

/**
 * On the player's side: it stays near them, and when another monster comes
 * close it lines up with it and shoots.
 */
public class AllyBrain implements MonsterBrain {

    private static final double SIGHT_TILES = 7;
    private static final double NEAR_TILES = 2.5;

    @Override
    public void think(Monster monster) {
        Optional<Entity> enemy = monster.nearestEnemyOfThePlayer(SIGHT_TILES);
        if (enemy.isEmpty()) {
            monster.accompanyPlayer(NEAR_TILES);
        } else if (monster.inClearLine(enemy.get())) {
            monster.faceTowards(enemy.get());
            monster.holdStill();
            monster.shoot();
        } else {
            monster.chase(enemy.get());
        }
    }
}
