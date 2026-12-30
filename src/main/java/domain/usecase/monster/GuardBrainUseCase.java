package domain.usecase.monster;

/** Protects the player: it stays with them and fights whoever comes close. */
public class GuardBrainUseCase extends AllyBrainUseCase {

    private static final double SIGHT_TILES = 7;
    // Farther than this from the player it leaves the fight and goes back to them...
    private static final double LEASH_TILES = 6;
    // ...until it is this close again: if not, it would come and go between them and the enemy
    private static final double BACK_TILES = 3.5;
    // On its way back it only fights whoever is touching it
    private static final double IN_THE_WAY_TILES = 1;

    private boolean goingBack;

    @Override
    public void think(MonsterUseCase monsterUseCase) {
        goingBack = monsterUseCase.senses().tilesToPlayer() > (goingBack ? BACK_TILES : LEASH_TILES);
        if (!fight(monsterUseCase, goingBack ? IN_THE_WAY_TILES : SIGHT_TILES)) {
            follow(monsterUseCase);
        }
    }
}
