package domain.model.hack;

/**
 * An electronic pulse, drawn as a wave. Immutable.
 *
 * @param frequency how many waves there are, 0..{@link #MAX}
 * @param amplitude how tall they are, 0..{@link #MAX}
 */
public record PulseWave(int frequency, int amplitude) {

    /** The end of both dials. */
    public static final int MAX = 100;

    /** What can be tuned of a wave. */
    public enum Dial { FREQUENCY, AMPLITUDE }

    /** @throws IllegalArgumentException if a value is outside its dial */
    public PulseWave {
        if (Math.clamp(frequency, 0, MAX) != frequency || Math.clamp(amplitude, 0, MAX) != amplitude) {
            throw new IllegalArgumentException("Outside the dials: " + frequency + ", " + amplitude);
        }
    }

    /** @return the value of that dial */
    public int at(Dial dial) {
        return dial == Dial.FREQUENCY ? frequency : amplitude;
    }

    /**
     * @param value where the dial is left; past an end, it stays at the end
     * @return the same wave with that dial moved
     */
    public PulseWave with(Dial dial, int value) {
        int kept = Math.clamp(value, 0, MAX);
        return dial == Dial.FREQUENCY ? new PulseWave(kept, amplitude) : new PulseWave(frequency, kept);
    }

    /** @return how alike they are, in percent: 100 if they are the same */
    public int match(PulseWave other) {
        return MAX - (Math.abs(frequency - other.frequency) + Math.abs(amplitude - other.amplitude)) / 2;
    }
}
