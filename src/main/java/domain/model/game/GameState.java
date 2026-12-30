package domain.model.game;

/**
 * The screens or modes the game can be in. Each one has its own input
 * handler (domain.usecase.input) and its own screen (infrastructure.drivenadapters.ui).
 */
public enum GameState {
    TITLE,
    PLAY,
    PAUSE,
    DIALOGUE,
    CHARACTER,
    MAP,
    OPTIONS,
    GRAPHICS,
    SOUND,
    GAME_OVER,
    TRANSITION,
    TRADE,
    SAVE,
    SLOTS,
    HACKING,
    WORKSHOP,
    CRAFTING,
    CUTSCENE
}
