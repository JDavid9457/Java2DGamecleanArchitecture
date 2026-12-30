package domain.usecase.quest;

import java.util.Objects;
import java.util.Optional;

import domain.model.errand.Errand;
import domain.model.errand.ErrandState;
import domain.model.game.SoundId;
import domain.model.quest.QuestStep;
import domain.model.text.Wording;
import domain.usecase.entity.Player;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.GameText;

/** What an animal with a collar wants, what it gives for it and what it knows, once VEGA translates. */
class CollarErrand implements Errand {

    static final int EXP = 20;

    private final Surroundings game;
    private final Collar who;

    /**
     * @param game the place, not null
     * @param who  which animal, not null
     */
    CollarErrand(Surroundings game, Collar who) {
        this.game = Objects.requireNonNull(game, "game");
        this.who = Objects.requireNonNull(who, "who");
    }

    @Override
    public Optional<String> talk() {
        if (!game.quests().isDone(QuestStep.INSTALL_TRANSLATOR)) {
            return Optional.empty();
        }
        return Optional.of(switch (game.errands().state(who.errand())) {
            case NOT_ASKED -> meet();
            case ASKED -> CollarHunt.isReady(who, game.player()) ? finish() : who.asks();
            case DONE -> who.hint();
        });
    }

    private String meet() {
        if (who.favour().isEmpty()) {
            return who.asks() + Wording.PAGE + finish();
        }
        game.errands().set(who.errand(), ErrandState.ASKED);
        return who.asks();
    }

    private String finish() {
        game.errands().set(who.errand(), ErrandState.DONE);
        game.events().playSound(SoundId.POWER_UP);
        who.favour().ifPresent(favour -> {
            favour.wanted().takeFrom(game.player());
            new Gifts(game).give(favour.gift().apply(game.events()));
        });
        String words = who.thanks() + learn();
        if (new CollarHunt(game).isOver()) {
            game.quests().advance();
        }
        return words;
    }

    // Going up a level opens a window of its own, which this one would cover: it is one more page
    private String learn() {
        Player player = game.player();
        int before = player.growth().progress().experience().level();
        game.events().showMessage(GameText.EXP_GAINED.formatted(EXP));
        player.growth().gainExp(EXP);
        int now = player.growth().progress().experience().level();
        return now > before ? Wording.PAGE + GameText.LEVEL_UP.formatted(now) : "";
    }
}
