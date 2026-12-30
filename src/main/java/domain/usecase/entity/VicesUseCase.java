package domain.usecase.entity;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.character.Intoxication;
import domain.model.entity.ParticleStyle;
import domain.model.game.SoundId;
import domain.model.geometry.Direction;
import domain.model.geometry.Velocity;
import domain.model.text.GameText;

/**
 * What the player does with a bottle, a cigarette or a mushroom, and what
 * comes after: they stagger, throw up, let out smoke or see what is not there.
 */
class VicesUseCase {

    private static final int CIGARETTE_FRAMES = 10 * 60;
    private static final int VISIONS_FRAMES = 25 * 60;
    private static final int PUFF_EVERY = 35;
    private static final int MANA_EVERY = 4 * 60;
    // A drink gives a heart back, being sick takes it away, and a cigarette costs half
    private static final int DRINK_LIFE = 2;
    private static final int SICK_DAMAGE = 2;
    private static final int SMOKE_DAMAGE = 1;
    private static final int SMOKE_MANA = 2;
    // From the second drink on, every so often the feet go another way
    private static final double STAGGERS_FROM = 0.3;
    private static final int STAGGER_EVERY = 100;
    private static final int LONGEST_STAGGER = 26;
    private static final int SPIT_EVERY = 5;
    private static final ParticleStyle SPIT = new ParticleStyle(0x9DB83A, 6, 2, 16); // sickly green

    private final Surroundings game;
    private final PlayerUseCase playerUseCase;
    private final Intoxication state = new Intoxication();
    private int frames;

    VicesUseCase(Surroundings game, PlayerUseCase playerUseCase) {
        this.game = game;
        this.playerUseCase = playerUseCase;
    }

    Intoxication state() {
        return state;
    }

    void drink() {
        game.events().playSound(SoundId.GULP);
        playerUseCase.life().restore(DRINK_LIFE);
        if (state.drink()) {
            throwUp();
        } else {
            playerUseCase.sayOneOf(GameText.DRUNK_LINES.lines());
        }
    }

    void smoke() {
        game.events().playSound(SoundId.LIGHTER);
        state.smoke(CIGARETTE_FRAMES);
        playerUseCase.mana().restore(SMOKE_MANA);
        hurtWithoutKilling(SMOKE_DAMAGE);
        playerUseCase.sayOneOf(GameText.SMOKING_LINES.lines());
    }

    void hallucinate() {
        game.events().playSound(SoundId.GULP);
        state.hallucinate(VISIONS_FRAMES);
        playerUseCase.sayOneOf(GameText.VISION_LINES.lines());
    }

    /** One frame: everything wears off a little, and shows. */
    void update() {
        frames++;
        state.tick();
        if (state.isSmoking() && frames % PUFF_EVERY == 0) {
            game.world().particles.add(new SmokeUseCase(game, playerUseCase));
        }
        if (state.isSick() && frames % SPIT_EVERY == 0) {
            Velocity forward = new Velocity(playerUseCase.direction().dx(), Math.max(0, playerUseCase.direction()
                    .dy()));
            game.world().particles.add(new ParticleUseCase(game, playerUseCase, SPIT, forward));
        }
        // The mushrooms open the mind: the magic comes back by itself
        if (state.visionsLeft() > 0 && frames % MANA_EVERY == 0) {
            playerUseCase.mana().restore(1);
        }
    }

    /**
     * @param wanted where they mean to go, not null
     * @return where their feet take them: now and then, to one side when they are drunk
     */
    Direction stagger(Direction wanted) {
        double drunk = state.drunkenness();
        if (drunk < STAGGERS_FROM || frames % STAGGER_EVERY >= LONGEST_STAGGER * drunk) {
            return wanted;
        }
        boolean oneSide = frames / STAGGER_EVERY % 2 == 0;
        if (wanted.dx() != 0) {
            return oneSide ? Direction.UP : Direction.DOWN;
        }
        return oneSide ? Direction.LEFT : Direction.RIGHT;
    }

    private void throwUp() {
        game.events().playSound(SoundId.VOMIT);
        game.events().showMessage(GameText.THREW_UP.text());
        hurtWithoutKilling(SICK_DAMAGE);
        game.world().particles.add(new PuddleUseCase(game, playerUseCase));
        playerUseCase.sayOneOf(GameText.SICK_LINES.lines());
    }

    private void hurtWithoutKilling(int damage) {
        playerUseCase.life().drain(Math.min(damage, Math.max(0, playerUseCase.life().current() - 1)));
    }
}
