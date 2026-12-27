package domain.model.character;

/**
 * What drink, tobacco and mushrooms do to the player: how drunk they are,
 * whether they are seeing things, smoking or being sick. Everything wears off.
 */
public final class Intoxication {

    /** With this many drinks close together the player throws up. */
    public static final int DRINKS_TO_VOMIT = 4;

    /** What one drink lasts (60 frames a second). */
    public static final int DRINK_FRAMES = 30 * 60;

    /** How long being sick takes. */
    public static final int SICK_FRAMES = 2 * 60;

    // The visions come and go little by little
    private static final double FADE_IN = 8;
    private static final double FADE_OUT = 4;

    private final TimedEffect drink = new TimedEffect();
    private final TimedEffect sickness = new TimedEffect();
    private final TimedEffect visions = new TimedEffect();
    private final TimedEffect cigarette = new TimedEffect();
    private int drinks;

    /**
     * One more drink.
     *
     * @return true if it was one too many: they throw up, and are left a little drunk
     */
    public boolean drink() {
        drinks++;
        drink.start(DRINK_FRAMES);
        if (drinks < DRINKS_TO_VOMIT) {
            return false;
        }
        drinks = 1;
        sickness.start(SICK_FRAMES);
        return true;
    }

    /** @param frames how long they see things, &gt;= 1 */
    public void hallucinate(int frames) {
        visions.start(frames);
    }

    /** @param frames how long the cigarette lasts, &gt;= 1 */
    public void smoke(int frames) {
        cigarette.start(frames);
    }

    /** One frame passes: the drinks wear off one at a time. */
    public void tick() {
        sickness.tick();
        visions.tick();
        cigarette.tick();
        drink.tick();
        if (drinks > 0 && !drink.isActive()) {
            drinks--;
            if (drinks > 0) {
                drink.start(DRINK_FRAMES);
            }
        }
    }

    /** Completely sober at once (a new game). */
    public void clear() {
        drinks = 0;
        drink.stop();
        sickness.stop();
        visions.stop();
        cigarette.stop();
    }

    /** @return 0 sober .. almost 1 about to throw up */
    public double drunkenness() {
        return drinks == 0 ? 0 : (drinks - 1 + drink.left()) / DRINKS_TO_VOMIT;
    }

    /** @return how strong the visions are: 0 none .. 1 */
    public double visions() {
        double left = visions.left();
        return visions.isActive() ? Math.min(1, Math.min((1 - left) * FADE_IN, left * FADE_OUT)) : 0;
    }

    /** @return how much of the visions is left: 1 just started, 0 none */
    public double visionsLeft() {
        return visions.isActive() ? visions.left() : 0;
    }

    /** True while they throw up: they can do nothing else. */
    public boolean isSick() {
        return sickness.isActive();
    }

    /** True while the cigarette lasts. */
    public boolean isSmoking() {
        return cigarette.isActive();
    }
}
