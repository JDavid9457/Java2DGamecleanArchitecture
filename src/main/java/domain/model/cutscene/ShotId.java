package domain.model.cutscene;

/** What the camera shows in each shot of a scene. How it is drawn is decided by the presentation. */
public enum ShotId {
    /** The engineer in their seat. */
    CABIN,
    /** Through the window: missiles bring another plane down. */
    WINDOW,
    /** Theirs is hit. */
    IMPACT,
    /** From outside: the plane falls. */
    FALLING,
    /** Don Rogelio sees it cross the sky. */
    WITNESS,
    /** It hits the ground. */
    CRASH,
    /** Don Rogelio rides his bicycle to the place. */
    BICYCLE,
    /** Black, with a few words. */
    BLACK
}
