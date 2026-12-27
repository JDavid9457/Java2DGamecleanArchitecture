package domain.model.hack;

/** What a hacked machine can be told to do, in the order the phone lists them. */
public enum HackOrder {
    /** It switches itself off for good and leaves what it carried. */
    SHUT_DOWN,
    /** It blows up after a few seconds. */
    OVERLOAD
}
