package domain.usecase.monster;

import domain.usecase.monster.gateway.MonsterBrain;

/**
 * A guard with a gun: it patrols until it sees the player (in front of it,
 * lined up and with no wall between) or hears them very close; then it stops
 * and fires at them. If the player slips out of sight it goes after them for
 * a while, then back to its patrol.
 */
public class GunnerBrainUseCase implements MonsterBrain {

    private final double sightTiles;
    private final double hearingTiles;
    private final int searchFrames;
    private int searchLeft;

    /**
     * @param sightTiles   how far it sees, in front of it, &gt; 0
     * @param hearingTiles closer than this it notices the player whichever way it faces, &gt;= 0
     * @param searchFrames how long it looks for a player that slipped out of sight, &gt;= 0
     * @throws IllegalArgumentException if a value is out of range
     */
    public GunnerBrainUseCase(double sightTiles, double hearingTiles, int searchFrames) {
        if (sightTiles <= 0 || hearingTiles < 0 || searchFrames < 0) {
            throw new IllegalArgumentException("Invalid gunner: sight " + sightTiles + ", hearing " + hearingTiles
                    + ", search " + searchFrames);
        }
        this.sightTiles = sightTiles;
        this.hearingTiles = hearingTiles;
        this.searchFrames = searchFrames;
    }

    @Override
    public void think(MonsterUseCase monsterUseCase) {
        // Silent boots only help while it is not looking for the player
        double share = isSearching() ? 1 : monsterUseCase.senses().preyNoticeability();
        if (monsterUseCase.senses().tilesToPrey() <= hearingTiles * share) {
            monsterUseCase.facePrey();
        }
        if (monsterUseCase.senses().seesPrey(sightTiles * share)) {
            searchLeft = searchFrames;
            monsterUseCase.aimAtPrey();
            return;
        }
        monsterUseCase.lowerWeapon();
        if (searchLeft > 0) {
            searchLeft--;
            monsterUseCase.chasePrey();
        } else {
            monsterUseCase.wander();
        }
    }

    // Shot at, it goes looking for whoever did it
    @Override
    public void hurt(MonsterUseCase monsterUseCase) {
        searchLeft = searchFrames;
    }

    // It goes to see who is shooting
    @Override
    public void hear(MonsterUseCase monsterUseCase) {
        hurt(monsterUseCase);
    }

    /** @return true while it looks for a player it lost sight of */
    public boolean isSearching() {
        return searchLeft > 0;
    }
}
