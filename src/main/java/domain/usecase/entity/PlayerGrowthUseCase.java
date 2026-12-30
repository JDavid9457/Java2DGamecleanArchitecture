package domain.usecase.entity;

import domain.model.character.CharacterProgress;
import domain.model.character.CoreStats;
import domain.model.character.Experience;
import domain.model.game.SoundId;
import domain.model.rules.gateway.DifficultyRules;
import domain.model.text.GameText;
import domain.usecase.entity.gateway.PlayerSurroundings;

/**
 * How strong the player is: experience, levels, and the attack and defense that come from them and from what is in
 * hand.
 */
public class PlayerGrowthUseCase {

    private final PlayerSurroundings game;
    private final PlayerUseCase playerUseCase;

    /**
     * @param game          gives the rules, not null
     * @param playerUseCase who grows, not null
     */
    PlayerGrowthUseCase(PlayerSurroundings game, PlayerUseCase playerUseCase) {
        this.game = game;
        this.playerUseCase = playerUseCase;
    }

    public int calculateAttack() {
        return playerUseCase.attack = game.combatRules().attackPower(playerUseCase.strength, playerUseCase.equipment()
                .weapon().attackValue());
    }

    public int calculateDefense() {
        return playerUseCase.defense = game.combatRules().defensePower(playerUseCase.dexterity, playerUseCase
                .equipment().shield().defenseValue());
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
        playerUseCase.exp += amount;
        checkLevelUp();
    }

    public void checkLevelUp() {
        CharacterProgress progress = progress();
        if (!game.levelingRules().canLevelUp(progress)) {
            return;
        }

        applyProgress(game.levelingRules().levelUp(progress));
        playerUseCase.attack = calculateAttack();
        playerUseCase.defense = calculateDefense();

        playerUseCase.events().playSound(SoundId.LEVEL_UP);
        playerUseCase.events().showDialogue(GameText.LEVEL_UP.formatted(playerUseCase.level));
    }

    /** @return how the enemies keep up with that level, never null */
    public DifficultyRules difficulty() {
        return game.difficultyRules();
    }

    /** @return the player's level, &gt;= 1 */
    public int level() {
        return playerUseCase.level;
    }

    /** @return level, experience, maximum life, strength and dexterity, as they are now */
    public CharacterProgress progress() {
        return new CharacterProgress(
                new Experience(playerUseCase.level, playerUseCase.exp, playerUseCase.nextLevelExp),
                new CoreStats(playerUseCase.life().max(), playerUseCase.strength, playerUseCase.dexterity));
    }

    private void applyProgress(CharacterProgress progress) {
        playerUseCase.level = progress.experience().level();
        playerUseCase.exp = progress.experience().exp();
        playerUseCase.nextLevelExp = progress.experience().nextLevelExp();
        playerUseCase.life().changeMax(progress.stats().maxLife());
        playerUseCase.strength = progress.stats().strength();
        playerUseCase.dexterity = progress.stats().dexterity();
    }

    /**
     * Sets level, experience, strength and dexterity (used when loading a
     * saved game); attack and defense are worked out again.
     */
    public void setProgress(CharacterProgress progress) {
        applyProgress(progress);
        playerUseCase.attack = calculateAttack();
        playerUseCase.defense = calculateDefense();
    }
}
