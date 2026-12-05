package com.typingmaster.model;

/**
 * Encapsulates a single keystroke action performed by the user.
 * Stored inside the TypingStack for undoing keystrokes or whole words.
 */
public class TypingAction {
    private final int index;
    private final char typedChar;
    private final char expectedChar;
    private final boolean wasMistake;
    private final long timestampMillis;

    public TypingAction(int index, char typedChar, char expectedChar, boolean wasMistake) {
        this.index = index;
        this.typedChar = typedChar;
        this.expectedChar = expectedChar;
        this.wasMistake = wasMistake;
        this.timestampMillis = System.currentTimeMillis();
    }

    public int getIndex() {
        return index;
    }

    public char getTypedChar() {
        return typedChar;
    }

    public char getExpectedChar() {
        return expectedChar;
    }

    public boolean wasMistake() {
        return wasMistake;
    }

    public long getTimestampMillis() {
        return timestampMillis;
    }

    @Override
    public String toString() {
        return "TypingAction[idx=" + index + ", typed='" + typedChar + "', exp='" + expectedChar + 
               "', err=" + wasMistake + "]";
    }
}

