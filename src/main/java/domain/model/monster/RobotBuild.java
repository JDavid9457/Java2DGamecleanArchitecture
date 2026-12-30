package domain.model.monster;

/**
 * What a robot can take and do, as an enemy or on the player's side.
 *
 * @param speed  pixels it walks each frame, &gt;= 1
 * @param life   its life points, &gt;= 1
 * @param attack how much it hurts whoever it runs into, &gt;= 0
 * @param armour what is taken from each hit, &gt;= 0
 * @throws IllegalArgumentException if a value is out of range
 */
public record RobotBuild(int speed, int life, int attack, int armour) {

    public RobotBuild {
        if (speed < 1 || life < 1 || attack < 0 || armour < 0) {
            throw new IllegalArgumentException("Invalid robot: speed " + speed + ", life " + life + ", attack "
                    + attack + ", armour " + armour);
        }
    }
}
