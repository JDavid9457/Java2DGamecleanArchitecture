package domain.usecase.entity;

/** What follows a hit: for a moment it cannot be hurt again, and its health bar is seen for a while. */
public class RecoveryUseCase {

    // The health bar stays visible for 10 seconds after being hit
    private static final int HP_BAR_VISIBLE_FRAMES = 600;

    private boolean invincible;
    private int invincibleFrames;
    private boolean healthBarVisible;
    private int healthBarFrames;

    /** It has just been hit. */
    void start() {
        invincible = true;
    }

    /** It can be hurt again right now. */
    void end() {
        invincible = false;
    }

    /** @return true while it cannot be hurt again */
    boolean isActive() {
        return invincible;
    }

    /** @return true if its health bar is shown now */
    boolean isHealthBarVisible() {
        return healthBarVisible;
    }

    /**
     * One frame went by.
     *
     * @param frames how long it cannot be hurt, &gt;= 1
     */
    public void tick(int frames) {
        if (invincible && ++invincibleFrames > frames) {
            invincible = false;
            invincibleFrames = 0;
        }
    }

    /** One frame went by for the health bar. */
    void tickHealthBar() {
        if (invincible) {
            healthBarVisible = true;
            healthBarFrames = 0;
        } else if (healthBarVisible && ++healthBarFrames > HP_BAR_VISIBLE_FRAMES) {
            healthBarFrames = 0;
            healthBarVisible = false;
        }
    }
}
