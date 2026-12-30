package domain.usecase.monster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.text.GameText;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.RedPotionUseCase;
import org.junit.jupiter.api.Test;

/** Enemies shout while after the player and complain when knocked out; the player swears when out of things. */
class TalkTest {

    private static final int TILE = 48;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();

    private <T extends MonsterUseCase> T nextToThePlayer(T monster) {
        monster.moveTo(playerUseCase.worldX() + TILE, playerUseCase.worldY());
        return monster;
    }

    private String said(MonsterUseCase monster) {
        return monster.speech().line().orElse("");
    }

    private void chaseUntilItTalks(MonsterUseCase monster) {
        for (int i = 0; i < 2000 && monster.speech().line().isEmpty(); i++) {
            monster.chasePlayer();
            monster.speech().tick();
        }
    }

    @Test
    void eachEnemyShoutsItsOwnLines() {
        List<MonsterUseCase> enemies = List.of(new SoldierUseCase(game), new ZombieUseCase(game),
                new RobotUseCase(game), new BanditUseCase(game));
        List<List<String>> lines = List.of(GameText.SOLDIER_LINES.lines(), GameText.ZOMBIE_LINES.lines(),
                GameText.ROBOT_LINES.lines(),
                GameText.BANDIT_LINES.lines());

        for (int i = 0; i < enemies.size(); i++) {
            MonsterUseCase enemy = nextToThePlayer(enemies.get(i));
            chaseUntilItTalks(enemy);

            assertTrue(lines.get(i).contains(said(enemy)), enemy.getClass().getSimpleName() + ": " + said(enemy));
        }
    }

    @Test
    void aStoneMakesItComplainAndABottleMakesItSleepy() {
        SoldierUseCase stoned = new SoldierUseCase(game);
        ZombieUseCase bottled = new ZombieUseCase(game);

        stoned.stun(60);
        bottled.makeDizzy(60);

        assertTrue(GameText.STUNNED_LINES.lines().contains(said(stoned)));
        assertTrue(GameText.DIZZY_LINES.lines().contains(said(bottled)));
    }

    @Test
    void aRobotMakesFunOfTheBottle() {
        RobotUseCase robotUseCase = new RobotUseCase(game);

        robotUseCase.makeDizzy(60);

        assertEquals(GameText.ROBOT_NOT_DIZZY.text(), said(robotUseCase));
    }

    @Test
    void drinkingTheLastPotionThePlayerComplains() {
        playerUseCase.life().drain(4);
        RedPotionUseCase potion = new RedPotionUseCase(game.events());
        potion.pickUp(playerUseCase);

        potion.useFromInventory(playerUseCase);

        assertTrue(GameText.LAST_ONE_LINES.lines().contains(playerUseCase.speech().line().orElse("")));
    }

    @Test
    void theFirstOfTwoPotionsSaysNothing() {
        playerUseCase.life().drain(4);
        new RedPotionUseCase(game.events()).pickUp(playerUseCase);
        new RedPotionUseCase(game.events()).pickUp(playerUseCase);

        playerUseCase.inventory().get(playerUseCase.inventory().size() - 1).useFromInventory(playerUseCase);

        assertTrue(playerUseCase.speech().line().isEmpty());
    }
}
