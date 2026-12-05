package com.typingmaster.model;

/**
 * Model representing a typing paragraph / challenge.
 * Enqueued and dequeued through the ChallengeQueue.
 */
public class TypingChallenge {
    private final String id;
    private final String title;
    private final String category;
    private final String difficulty; // Easy, Medium, Hard, Expert
    private final String text;
    private final int defaultDurationSeconds;

    public TypingChallenge(String id, String title, String category, String difficulty, String text, int defaultDurationSeconds) {
        this.id = id;
        this.title = title;
        this.category = category;
        this.difficulty = difficulty;
        this.text = text;
        this.defaultDurationSeconds = defaultDurationSeconds;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getCategory() {
        return category;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public String getText() {
        return text;
    }

    public int getDefaultDurationSeconds() {
        return defaultDurationSeconds;
    }

    public int getWordCount() {
        if (text == null || text.trim().isEmpty()) return 0;
        return text.trim().split("\\s+").length;
    }

    @Override
    public String toString() {
        return title + " [" + difficulty + " - " + getWordCount() + " words]";
    }
}

