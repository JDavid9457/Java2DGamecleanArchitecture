package domain.model.hack;

/** What a hacked robot can be told to do, in the order the phone lists them. */
public enum HackOrder {
    /** It stays with the player and fights whoever comes close. */
    PROTECT,
    /** It goes after the nearest enemy, whoever it is. */
    ATTACK,
    /** It walks to a place the player chooses and guards it. */
    GO_TO,
    /** It goes on its own through what nobody has seen, drawing the map. */
    EXPLORE,
    /** It stands still while the player repairs it with charges of the laser gun. */
    REPAIR,
    /** It switches itself off for good and leaves what it carried. */
    /** In the mine, dig for the player; anywhere else, bring the parts of the truck and fit them. */
    WORK,
    SHUT_DOWN,
    /** It runs at the nearest enemy and blows up. */
    BLOW_UP
}
