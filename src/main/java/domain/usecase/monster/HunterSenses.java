package domain.usecase.monster;

/**
 * How far a hunting monster notices the player, when it gives up and how far
 * it aims its projectile, in tiles; and how hurt it must be to run away.
 *
 * @param sightTiles  it starts chasing when the player comes this close, &gt; 0
 * @param giveUpTiles it stops chasing when the player gets this far, &gt;= sightTiles
 * @param shootTiles  while chasing, it throws at a player lined up this close; 0 = it never aims, &gt;= 0
 * @param fleeAtPercent with this part of its life or less (0 to 100) it runs from a nearby player; 0 = it never flees
 * @throws IllegalArgumentException if a value is out of range
 */
public record HunterSenses(double sightTiles, double giveUpTiles, double shootTiles, int fleeAtPercent) {

    public HunterSenses {
        if (sightTiles <= 0 || giveUpTiles < sightTiles || shootTiles < 0 || fleeAtPercent < 0 || fleeAtPercent > 100) {
            throw new IllegalArgumentException("Invalid senses: sight " + sightTiles + ", give up " + giveUpTiles
                    + ", shoot " + shootTiles + ", flee at " + fleeAtPercent + "%");
        }
    }
}
