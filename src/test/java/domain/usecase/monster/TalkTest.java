package domain.usecase.monster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Player;
import domain.usecase.item.RedPotion;
import domain.usecase.text.GameText;
import org.junit.jupiter.api.Test;

/** Enemies shout while after the player and complain when knocked out; the player swears when out of things. */
class TalkTest {

    private static final int TILE = 48;

    private final GameContext game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final Player player = game.player();

    private <T extends Monster> T nextToThePlayer(T monster) {
        monster.moveTo(player.worldX() + TILE, player.worldY());
        return monster;
    }

    private String said(Monster monster) {
        return monster.speech().line().orElse("");
    }

    private void chaseUntilItTalks(Monster monster) {
        for (int i = 0; i < 2000 && monster.speech().line().isEmpty(); i++) {
            monster.chasePlayer();
            monster.speech().tick();
        }
    }

    @Test
    void eachEnemyShoutsItsOwnLines() {
        List<Monster> enemies = List.of(new Soldier(game), new Zombie(game), new Robot(game), new Bandit(game));
        List<List<String>> lines = List.of(GameText.SOLDIER_LINES.lines(), GameText.ZOMBIE_LINES.lines(), GameText.ROBOT_LINES.lines(),
                GameText.BANDIT_LINES.lines());

        for (int i = 0; i < enemies.size(); i++) {
            Monster enemy = nextToThePlayer(enemies.get(i));
            chaseUntilItTalks(enemy);

            assertTrue(lines.get(i).contains(said(enemy)), enemy.getClass().getSimpleName() + ": " + said(enemy));
        }
    }

    @Test
    void aStoneMakesItComplainAndABottleMakesItSleepy() {
        Soldier stoned = new Soldier(game);
        Zombie bottled = new Zombie(game);

        stoned.stun(60);
        bottled.makeDizzy(60);

        assertTrue(GameText.STUNNED_LINES.lines().contains(said(stoned)));
        assertTrue(GameText.DIZZY_LINES.lines().contains(said(bottled)));
    }

    @Test
    void aRobotMakesFunOfTheBottle() {
        Robot robot = new Robot(game);

        robot.makeDizzy(60);

        assertEquals(GameText.ROBOT_NOT_DIZZY.text(), said(robot));
    }

    @Test
    void drinkingTheLastPotionThePlayerComplains() {
        player.life().drain(4);
        RedPotion potion = new RedPotion(game.events());
        potion.pickUp(player);

        potion.useFromInventory(player);

        assertTrue(GameText.LAST_ONE_LINES.lines().contains(player.speech().line().orElse("")));
    }

    @Test
    void theFirstOfTwoPotionsSaysNothing() {
        player.life().drain(4);
        new RedPotion(game.events()).pickUp(player);
        new RedPotion(game.events()).pickUp(player);

        player.inventory().get(player.inventory().size() - 1).useFromInventory(player);

        assertTrue(player.speech().line().isEmpty());
    }
}
