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
    /** The robot is under control: what it has to do. */
    CHOOSING,
    /** Where it has to go. */
    PLACING
}
