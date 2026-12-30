package domain.usecase.quest;

import java.util.Objects;
import java.util.Optional;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.errand.gateway.Errand;
import domain.model.errand.ErrandState;
import domain.model.game.SoundId;
import domain.model.quest.QuestStep;
import domain.model.text.GameText;
import domain.model.text.gateway.WordingRepository;
import domain.usecase.entity.PlayerUseCase;

/** What an animal with a collar wants, what it gives for it and what it knows, once VEGA translates. */
class CollarErrandUseCase implements Errand {

    static final int EXP = 20;

    private final Surroundings game;
    private final CollarUseCase who;

    /**
     * @param game the place, not null
     * @param who  which animal, not null
     */
    CollarErrandUseCase(Surroundings game, CollarUseCase who) {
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
            case ASKED -> CollarHuntUseCase.isReady(who, game.player()) ? finish() : who.asks();
            case DONE -> who.hint();
        });
    }

    private String meet() {
        if (who.favour().isEmpty()) {
            return who.asks() + WordingRepository.PAGE + finish();
        }
        game.errands().set(who.errand(), ErrandState.ASKED);
        return who.asks();
    }

    private String finish() {
        game.errands().set(who.errand(), ErrandState.DONE);
        game.events().playSound(SoundId.POWER_UP);
        who.favour().ifPresent(favour -> {
            favour.wanted().takeFrom(game.player());
            new GiftsUseCase(game).give(favour.gift().apply(game.events()));
        });
        String words = who.thanks() + learn();
        if (new CollarHuntUseCase(game).isOver()) {
            game.quests().advance();
        }
        return words;
    }

    // Going up a level opens a window of its own, which this one would cover: it is one more page
    private String learn() {
        PlayerUseCase playerUseCase = game.player();
        int before = playerUseCase.growth().progress().experience().level();
        game.events().showMessage(GameText.EXP_GAINED.formatted(EXP));
        playerUseCase.growth().gainExp(EXP);
        int now = playerUseCase.growth().progress().experience().level();
        return now > before ? WordingRepository.PAGE + GameText.LEVEL_UP.formatted(now) : "";
    }
}
