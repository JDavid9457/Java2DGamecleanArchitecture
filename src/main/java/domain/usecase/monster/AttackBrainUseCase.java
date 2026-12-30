package domain.usecase.monster;

/** Goes after the enemies of the player, wherever the player is; with nobody left to fight it comes back. */
public class AttackBrainUseCase extends AllyBrainUseCase {

    private static final double SIGHT_TILES = 20;

    @Override
    public void think(MonsterUseCase monsterUseCase) {
        if (!fight(monsterUseCase, SIGHT_TILES)) {
            follow(monsterUseCase);
        }
    }
}
