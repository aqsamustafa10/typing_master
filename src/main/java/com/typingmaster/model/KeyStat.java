package com.typingmaster.model;

/**
 * Statistics for an individual key/character on the keyboard.
 * Stored inside MistakeHashMap to analyze user accuracy on each character.
 */
public class KeyStat implements Comparable<KeyStat> {
    private final char character;
    private int totalAttempts;
    private int mistakes;

    public KeyStat(char character) {
        this.character = character;
        this.totalAttempts = 0;
        this.mistakes = 0;
    }

    public synchronized void recordAttempt(boolean wasMistake) {
        totalAttempts++;
        if (wasMistake) {
            mistakes++;
        }
    }

    public synchronized void rollbackAttempt(boolean wasMistake) {
        if (totalAttempts > 0) totalAttempts--;
        if (wasMistake && mistakes > 0) mistakes--;
    }

    public char getCharacter() {
        return character;
    }

    public int getTotalAttempts() {
        return totalAttempts;
    }

    public int getMistakes() {
        return mistakes;
    }

    public int getCorrect() {
        return Math.max(0, totalAttempts - mistakes);
    }

    public double getErrorRate() {
        if (totalAttempts <= 0) return 0.0;
        return (mistakes * 100.0) / totalAttempts;
    }

    public double getAccuracy() {
        if (totalAttempts <= 0) return 100.0;
        return (getCorrect() * 100.0) / totalAttempts;
    }

    public String getDisplayChar() {
        if (character == ' ') return "[Space]";
        if (character == '\n') return "[Enter]";
        if (character == '\t') return "[Tab]";
        return String.valueOf(character);
    }

    @Override
    public int compareTo(KeyStat other) {
        // Higher error rate first, then higher mistake count
        int rateCompare = Double.compare(other.getErrorRate(), this.getErrorRate());
        if (rateCompare != 0) return rateCompare;
        return Integer.compare(other.mistakes, this.mistakes);
    }

    @Override
    public String toString() {
        return "'" + getDisplayChar() + "' -> Mistakes: " + mistakes + " / " + totalAttempts + 
               " (" + String.format("%.1f", getErrorRate()) + "% err)";
    }
}

