package domain.model.hack;

/** Ways to break into a robot with the phone. */
public enum HackTechnique {
    /** Guessing the five-letter password on the terminal. */
    PASSWORD,
    /** Stopping moving signal bars in the middle. */
    SIGNAL,
    /** Tuning an electronic pulse until it is like the target. */
    PULSE,
    /** Entering a sequence of directional commands. */
    COMMANDS,
    /** Rotating a 3x3 power grid so current reaches the core. */
    CIRCUITS,
    /** Probing a 3x3 system grid to hit vulnerabilities and avoid firewalls. */
    EXPLOIT;

    /** @return the next technique in rotation */
    public HackTechnique next() {
        HackTechnique[] all = values();
        return all[(ordinal() + 1) % all.length];
    }

    /** @return the previous technique in rotation */
    public HackTechnique previous() {
        HackTechnique[] all = values();
        return all[(ordinal() + all.length - 1) % all.length];
    }
}
