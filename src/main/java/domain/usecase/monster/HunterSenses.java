package domain.usecase.monster;

/**
 * How far a hunting monster notices the player, when it gives up and how far
 * it aims its projectile, in tiles.
 *
 * @param sightTiles  it starts chasing when the player comes this close, &gt; 0
 * @param giveUpTiles it stops chasing when the player gets this far, &gt;= sightTiles
 * @param shootTiles  while chasing, it throws at a player lined up this close; 0 = it never aims, &gt;= 0
 * @throws IllegalArgumentException if a distance is out of range
 */
public record HunterSenses(double sightTiles, double giveUpTiles, double shootTiles) {

    public HunterSenses {
        if (sightTiles <= 0 || giveUpTiles < sightTiles || shootTiles < 0) {
            throw new IllegalArgumentException("Invalid senses: sight " + sightTiles + ", give up " + giveUpTiles
                    + ", shoot " + shootTiles);
        }
    }
}
