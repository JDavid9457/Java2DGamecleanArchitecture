package domain.usecase.entity;

/**
 * Look and lifetime of the particles an entity throws (sparks of a fireball,
 * chips of a tree...). Immutable.
 *
 * @param color   particle color as 0xRRGGBB
 * @param size    side of the square in pixels, &gt;= 1
 * @param speed   pixels moved per velocity unit and frame, &gt;= 0
 * @param maxLife frames the particle lives, &gt;= 1
 */
public record ParticleStyle(int color, int size, int speed, int maxLife) {

    private static final int SPARK_SIZE = 6;
    private static final int SPARK_SPEED = 1;
    private static final int SPARK_LIFETIME_FRAMES = 20;

    /**
     * @throws IllegalArgumentException if a number is outside its range
     */
    public ParticleStyle {
        if (size < 1 || speed < 0 || maxLife < 1) {
            throw new IllegalArgumentException(
                    "Invalid particle style: size=" + size + ", speed=" + speed + ", maxLife=" + maxLife);
        }
    }

    /** The small brown/grey/red sparks every breakable thing in this game uses. */
    public static ParticleStyle smallSparks(int color) {
        return new ParticleStyle(color, SPARK_SIZE, SPARK_SPEED, SPARK_LIFETIME_FRAMES);
    }
}
