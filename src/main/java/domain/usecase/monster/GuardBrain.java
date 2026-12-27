package domain.usecase.monster;

/** Protects the player: it stays with them and fights whoever comes close. */
public class GuardBrain extends AllyBrain {

    private static final double SIGHT_TILES = 7;
    // Farther than this from the player it leaves the fight and goes back to them
    private static final double LEASH_TILES = 8;

    @Override
    public void think(Monster monster) {
        if (monster.tilesToPlayer() > LEASH_TILES || !fight(monster, SIGHT_TILES)) {
            follow(monster);
        }
    }
}
