package domain.usecase.entity;

/** What kind of thing an entity is; decides how the player can use or pick it up. */
public enum EntityType {
    PLAYER,
    NPC,
    MONSTER,
    /** Anything the player can pick up; what it does is decided by its class (domain.usecase.item.Item). */
    ITEM
}
