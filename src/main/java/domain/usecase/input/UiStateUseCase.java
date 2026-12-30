package domain.usecase.input;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import domain.model.game.GameState;
import domain.model.geometry.Box;
import domain.model.menu.MenuArea;
import domain.model.save.SlotSummary;
import domain.model.text.StoryText;
import domain.model.text.gateway.WordingRepository;
import domain.usecase.entity.EntityUseCase;

/**
 * What the screen is showing: the current game state, the menus and the
 * short messages. The input handlers change it and the screens draw it;
 * neither talks to the other directly.
 */
public class UiStateUseCase {

    /** Inventory grids are 5 columns wide. */
    public static final int INVENTORY_COLUMNS = 5;

    // A pick-up message stays on screen for 3 seconds (180 frames at 60 FPS)
    private static final int MESSAGE_DURATION_FRAMES = 180;

    private GameState gameState = GameState.TITLE;
    private int framesOnThisScreen;
    private String currentDialogue = "";
    public int selectedOption = 0;       // Selected option in the current menu
    public int subState = 0;             // Page inside Options or Trade
    public int playerSlotCol = 0;
    public int playerSlotRow = 0;
    public int merchantSlotCol = 0;
    public int merchantSlotRow = 0;
    public EntityUseCase merchant;              // Merchant the player is trading with
    // Where leaving the options window goes back to: the title screen or the game
    public GameState optionsReturnState = GameState.PLAY;

    // The list of saved games: what each slot has, and whether a slot is being chosen to save in (or to load)
    public List<SlotSummary> slots = List.of();
    public boolean choosingSlotToSave;
    // The slot chosen to save in, while the player confirms it
    public int slotToSave;

    // The pages of the dialogue still to be read
    private final Deque<String> nextPages = new ArrayDeque<>();
    // Frames until the dialogue box closes by itself; 0: it waits for Enter
    private int dialogueFramesLeft;

    private final List<Message> messages = new ArrayList<>();
    // More messages at once would not fit on the screen
    private static final int MAX_MESSAGES = 5;
    // The bar being dragged with the mouse, or null if none
    public MenuArea grabbedSlider;

    /** @return the screen the game is on; never null */
    public GameState state() {
        return gameState;
    }

    /**
     * Goes to another screen.
     *
     * @param state not null
     * @throws NullPointerException if state is null
     */
    public void changeState(GameState state) {
        gameState = Objects.requireNonNull(state, "state");
        framesOnThisScreen = 0;
    }

    /** One frame more on the same screen. */
    public void countFrame() {
        framesOnThisScreen++;
    }

    /** @return how many frames ago this screen came up, &gt;= 0 */
    public int framesOnThisScreen() {
        return framesOnThisScreen;
    }

    /** @return the text of the dialogue box (lines separated by \n); never null */
    public String dialogue() {
        return currentDialogue;
    }

    /**
     * Changes the text of the dialogue box without changing the screen.
     *
     * @param text not null
     * @throws NullPointerException if text is null
     */
    public void setDialogue(String text) {
        currentDialogue = Objects.requireNonNull(text, "text");
    }

    // Where the parts of the menu on screen were drawn, so the mouse can use them
    private final List<MenuArea> menuAreas = new ArrayList<>();

    private static final class Message {
        private final String text;
        private int age = 0;

        private Message(String text) {
            this.text = text;
        }
    }

    /** @return true if the world goes on: playing, or with the phone out */
    public boolean worldRuns() {
        return gameState == GameState.PLAY || gameState == GameState.HACKING;
    }

    /**
     * @return false during a scene and on the title screen, also while a menu is open from it
     *         (the options and their pages, the list to load a game): there is no world to draw behind them
     */
    public boolean showsWorld() {
        return gameState != GameState.TITLE && gameState != GameState.CUTSCENE && !menuOverTitle();
    }

    /** @return true if a menu opened from the title screen is showing: the options or the list to load a game */
    public boolean menuOverTitle() {
        return optionsOverTitle() || (gameState == GameState.SLOTS && !choosingSlotToSave);
    }

    /** @return true if the options window, or one of its pages, was opened from the title screen */
    public boolean optionsOverTitle() {
        boolean inOptions = gameState == GameState.OPTIONS || gameState == GameState.GRAPHICS
                || gameState == GameState.SOUND;
        return inOptions && optionsReturnState == GameState.TITLE;
    }

    /** Forgets where the menu parts were; called before drawing each frame. */
    public void clearMenuAreas() {
        menuAreas.clear();
    }

    /**
     * Remembers where a part of the menu was drawn on the game picture.
     *
     * @param area the part and where it is, not null
     * @throws NullPointerException if area is null
     */
    public void addMenuArea(MenuArea area) {
        menuAreas.add(Objects.requireNonNull(area, "area"));
    }

    /**
     * Remembers where a menu option was drawn: the same as adding a
     * {@link MenuArea#option} area.
     *
     * @param option the option, the same number as {@link #selectedOption}
     * @param area   where it is, in game pixels; not null
     * @throws NullPointerException if area is null
     */
    public void addOptionArea(int option, Box area) {
        addMenuArea(MenuArea.option(option, area));
    }

    /**
     * @return the menu part at this point of the game picture, or empty if
     *         there is none; if two overlap, the one added last (drawn on top)
     */
    public Optional<MenuArea> menuAreaAt(int x, int y) {
        for (int i = menuAreas.size() - 1; i >= 0; i--) {
            if (menuAreas.get(i).contains(x, y)) {
                return Optional.of(menuAreas.get(i));
            }
        }
        return Optional.empty();
    }

    /**
     * Opens the dialogue box.
     *
     * @param text       what to show, in pages separated by {@link StoryText#PAGE}, not null
     * @param closeAfter frames until it closes by itself and the game goes on; 0 to wait for Enter
     * @throws NullPointerException     if text is null
     * @throws IllegalArgumentException if closeAfter is negative
     */
    public void openDialogue(String text, int closeAfter) {
        if (closeAfter < 0) {
            throw new IllegalArgumentException("closeAfter must be >= 0 but was " + closeAfter);
        }
        nextPages.clear();
        nextPages.addAll(List.of(Objects.requireNonNull(text, "text").split(WordingRepository.PAGE)));
        currentDialogue = nextPages.poll();
        dialogueFramesLeft = closeAfter;
        changeState(GameState.DIALOGUE);
    }

    /** The page has been read: here comes the next one or, after the last, the box closes. */
    public void turnPage() {
        if (nextPages.isEmpty()) {
            closeDialogue();
        } else {
            currentDialogue = nextPages.poll();
        }
    }

    /** @return true if the dialogue goes on in another page */
    public boolean hasNextPage() {
        return !nextPages.isEmpty();
    }

    /** Closes the dialogue box and goes back to playing. */
    public void closeDialogue() {
        dialogueFramesLeft = 0;
        changeState(GameState.PLAY);
    }

    /** Called once per frame while the dialogue box is open: a notice closes when its time is over. */
    public void updateDialogue() {
        if (dialogueFramesLeft > 0 && --dialogueFramesLeft == 0) {
            closeDialogue();
        }
    }

    /** Index in the inventory list of the item at this grid position. */
    public static int itemIndexOnSlot(int slotCol, int slotRow) {
        return slotCol + (slotRow * INVENTORY_COLUMNS);
    }

    /**
     * A short message that stays on screen for a few seconds. If the same
     * text is already showing, it just stays longer (no copies piling up);
     * with too many, the oldest goes.
     */
    public void addMessage(String text) {
        messages.removeIf(message -> message.text.equals(text));
        messages.add(new Message(text));
        while (messages.size() > MAX_MESSAGES) {
            messages.remove(0);
        }
    }

    /** Texts of the messages currently on screen, oldest first. */
    public List<String> getMessages() {
        List<String> texts = new ArrayList<>();
        for (Message message : messages) {
            texts.add(message.text);
        }
        return texts;
    }

    /** Called once per frame while playing: old messages disappear. */
    public void update() {
        for (Message message : messages) {
            message.age++;
        }
        messages.removeIf(message -> message.age > MESSAGE_DURATION_FRAMES);
    }
}
