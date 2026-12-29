package domain.model.hack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.random.RandomGenerator;
import java.util.stream.IntStream;

import domain.model.validation.Preconditions;

/**
 * One of several words is the password. Each wrong one tells how many of its
 * letters are in the same place in the password, so the others can be ruled out.
 */
public class PasswordPuzzle {

    private final List<String> words;
    private final boolean[] tried;
    private final int password;
    private int mistakesLeft;
    private boolean solved;

    /**
     * @param bank         words to choose from, all different and equally long, at least {@code count}
     * @param count        how many are shown, &gt;= 1
     * @param mistakesLeft wrong words that are forgiven, &gt;= 0
     * @param random       chooses the words and the password, not null
     * @throws IllegalArgumentException if a number is out of range or the words are not equally long
     */
    public PasswordPuzzle(List<String> bank, int count, int mistakesLeft, RandomGenerator random) {
        Preconditions.requirePositive(count, "count");
        Preconditions.requireNonNegative(bank.size() - count, "words left over");
        if (bank.stream().mapToInt(String::length).distinct().count() != 1) {
            throw new IllegalArgumentException("All the words must be equally long: " + bank);
        }
        List<String> shuffled = new ArrayList<>(bank);
        Collections.shuffle(shuffled, Random.from(random));
        this.words = List.copyOf(shuffled.subList(0, count));
        this.tried = new boolean[count];
        this.password = random.nextInt(count);
        this.mistakesLeft = Preconditions.requireNonNegative(mistakesLeft, "mistakesLeft");
    }

    /**
     * The player says that is the password. A word already tried, or once it is over, changes nothing.
     *
     * @param word its place in {@link #words()}
     * @return how it is going now
     */
    public PuzzleStatus guess(int word) {
        if (status() == PuzzleStatus.RUNNING && !tried[word]) {
            tried[word] = true;
            solved = word == password;
            mistakesLeft -= solved ? 0 : 1;
        }
        return status();
    }

    /**
     * One of the wrong words not tried yet is taken away: it cannot be tried any more, and costs nothing.
     *
     * @param random which one, not null
     */
    public void ruleOut(RandomGenerator random) {
        int[] wrong = IntStream.range(0, words.size()).filter(i -> i != password && !tried[i]).toArray();
        if (status() == PuzzleStatus.RUNNING && wrong.length > 0) {
            tried[wrong[random.nextInt(wrong.length)]] = true;
        }
    }

    /** @return how it is going */
    public PuzzleStatus status() {
        if (solved) {
            return PuzzleStatus.SOLVED;
        }
        return mistakesLeft < 0 ? PuzzleStatus.FAILED : PuzzleStatus.RUNNING;
    }

    /** @return the words shown, always in the same order */
    public List<String> words() {
        return words;
    }

    /** @return true if that word was already tried, or taken away */
    public boolean isTried(int word) {
        return tried[word];
    }

    /** @return how many letters of that word are in the same place in the password */
    public int matches(int word) {
        String guess = words.get(word);
        String right = words.get(password);
        int same = 0;
        for (int i = 0; i < right.length(); i++) {
            same += guess.charAt(i) == right.charAt(i) ? 1 : 0;
        }
        return same;
    }

    /** @return how many mistakes are still forgiven, 0 to what it was given */
    public int mistakesLeft() {
        return Math.max(0, mistakesLeft);
    }
}
