package domain.model.hack;

/** What the phone is showing. */
public enum HackPhase {
    /** It is in the pocket. */
    OFF,
    /** Next to a robot: hack it or not. */
    MENU,
    /** Lining up the signal. */
    ALIGNING,
    /** Guessing the password. */
    GUESSING,
    /** Tuning the electronic pulse until it is like the target. */
    PULSING,
    /** Entering the command sequence. */
    SCRIPTING,
    /** Connecting the 3x3 circuit grid. */
    WIRING,
    /** Probing for vulnerabilities while avoiding firewalls. */
    EXPLOITING,
    /** The robot is under control: what it has to do. */
    CHOOSING,
    /** Where it has to go. */
    PLACING;

    /** @return what the phone shows while trying that way in */
    public static HackPhase of(HackTechnique technique) {
        return switch (technique) {
            case PASSWORD -> GUESSING;
            case SIGNAL -> ALIGNING;
            case PULSE -> PULSING;
            case COMMANDS -> SCRIPTING;
            case CIRCUITS -> WIRING;
            case EXPLOIT -> EXPLOITING;
        };
    }

    /** @return true if it covers the whole game, which waits behind it */
    public boolean coversTheGame() {
        return this == GUESSING || this == PULSING;
    }

    /** @return true while breaking into a robot that is not under control yet */
    public boolean isIntrusion() {
        return this != OFF && this != CHOOSING && this != PLACING;
    }
}
