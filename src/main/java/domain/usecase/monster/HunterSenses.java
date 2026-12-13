package domain.usecase.monster;

/**
 * How far a hunting monster notices the player and when it gives up, in tiles.
 *
 * @param sightTiles  it starts chasing when the player comes this close, &gt; 0
 * @param giveUpTiles it stops chasing when the player gets this far, &gt;= sightTiles
 * @throws IllegalArgumentException if a distance is out of range
 */
public record HunterSenses(double sightTiles, double giveUpTiles) {

    public HunterSenses {
        if (sightTiles <= 0 || giveUpTiles < sightTiles) {
            throw new IllegalArgumentException("Invalid senses: sight " + sightTiles + ", give up " + giveUpTiles);
        }
    }
}
