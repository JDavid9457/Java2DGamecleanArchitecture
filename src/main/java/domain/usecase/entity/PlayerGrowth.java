package domain.usecase.entity;

import domain.contracts.PlayerSurroundings;
import domain.model.character.CharacterProgress;
import domain.model.character.CoreStats;
import domain.model.character.Experience;
import domain.model.game.SoundId;
import domain.model.text.GameText;

/** How strong the player is: experience, levels, and the attack and defense that come from them and from what is in hand. */
public class PlayerGrowth {

    private final PlayerSurroundings game;
    private final Player player;

    /**
     * @param game   gives the rules, not null
     * @param player who grows, not null
     */
    PlayerGrowth(PlayerSurroundings game, Player player) {
        this.game = game;
        this.player = player;
    }

    public int calculateAttack() {
        return player.attack = game.combatRules().attackPower(player.strength, player.equipment().weapon().attackValue());
    }

    public int calculateDefense() {
        return player.defense = game.combatRules().defensePower(player.dexterity, player.equipment().shield().defenseValue());
    }

    /**
     * Adds experience (for killing a monster) and levels up if it is enough.
     *
     * @param amount &gt;= 0
     * @throws IllegalArgumentException if amount is negative
     */
    public void gainExp(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Experience gained must not be negative: " + amount);
        }
        player.exp += amount;
        checkLevelUp();
    }

    public void checkLevelUp() {
        CharacterProgress progress = progress();
        if (!game.levelingRules().canLevelUp(progress)) {
            return;
        }

        applyProgress(game.levelingRules().levelUp(progress));
        player.attack = calculateAttack();
        player.defense = calculateDefense();

        player.events().playSound(SoundId.LEVEL_UP);
        player.events().showDialogue(GameText.LEVEL_UP.formatted(player.level));
    }

    /** @return level, experience, maximum life, strength and dexterity, as they are now */
    public CharacterProgress progress() {
        return new CharacterProgress(
                new Experience(player.level, player.exp, player.nextLevelExp),
                new CoreStats(player.life().max(), player.strength, player.dexterity));
    }

    private void applyProgress(CharacterProgress progress) {
        player.level = progress.experience().level();
        player.exp = progress.experience().exp();
        player.nextLevelExp = progress.experience().nextLevelExp();
        player.life().changeMax(progress.stats().maxLife());
        player.strength = progress.stats().strength();
        player.dexterity = progress.stats().dexterity();
    }

    /**
     * Sets level, experience, strength and dexterity (used when loading a
     * saved game); attack and defense are worked out again.
     */
    public void setProgress(CharacterProgress progress) {
        applyProgress(progress);
        player.attack = calculateAttack();
        player.defense = calculateDefense();
    }
}
