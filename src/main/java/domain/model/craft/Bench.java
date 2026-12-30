package domain.model.craft;

import domain.model.text.GameText;

/** Where things are made: each one belongs to someone who knows about something. */
public enum Bench {
    /** Bruno's: tools, clothes and things that burn or blow up. */
    GADGETS(GameText.CRAFT_GADGETS, GameText.CRAFT_GADGETS_HELLO),
    /** Efraín's: robots and machines. */
    ROBOTS(GameText.CRAFT_ROBOTS, GameText.CRAFT_ROBOTS_HELLO);

    private final GameText title;
    private final GameText hello;

    Bench(GameText title, GameText hello) {
        this.title = title;
        this.hello = hello;
    }

    /** @return whose it is and what is made there */
    public GameText title() {
        return title;
    }

    /** @return what they say when someone comes */
    public GameText hello() {
        return hello;
    }
}
