package domain.model.rules.gateway;

/**
 * Contract for how the enemies keep up with the player: the higher the level
 * of the player, the harder they are. At level 1 everything is as it is.
 */
public interface DifficultyRules {

    /**
     * @param life  the life points of an enemy, &gt;= 0
     * @param level the player's level, &gt;= 1
     * @return the life points it has against a player of that level, never less than its own
     */
    int lifeAt(int life, int level);

    /**
     * @param attack the attack of an enemy or of what it fires, &gt;= 0
     * @param level  the player's level, &gt;= 1
     * @return its attack against a player of that level, never less than its own; 0 stays 0
     */
    int attackAt(int attack, int level);

    /**
     * What does not depend on the strength of the player (a grenade, the fire, their robots) keeps its worth.
     *
     * @param force how hard it hits, &gt;= 0
     * @param level the player's level, &gt;= 1
     * @return how hard it hits then, never less
     */
    int forceAt(int force, int level);

    /**
     * @param exp   the experience an enemy gives, &gt;= 0
     * @param level the player's level, &gt;= 1
     * @return what it gives a player of that level, never less
     */
    int expAt(int exp, int level);
}
