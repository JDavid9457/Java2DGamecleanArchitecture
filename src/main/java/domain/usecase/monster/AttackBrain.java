package domain.usecase.monster;

/** Goes after the enemies of the player, wherever the player is; with nobody left to fight it comes back. */
public class AttackBrain extends AllyBrain {

    private static final double SIGHT_TILES = 20;

    @Override
    public void think(Monster monster) {
        if (!fight(monster, SIGHT_TILES)) {
            follow(monster);
        }
    }
}
