package com.typingmaster.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Model representing a player's test result saved in the Leaderboard.
 */
public class PlayerScore implements Comparable<PlayerScore> {
    private int rank;
    private final String playerName;
    private final double netWpm;
    private final double grossWpm;
    private final double accuracy;
    private final int errors;
    private final int durationSeconds;
    private final String challengeTitle;
    private final String formattedDate;
    private final int score; // Calculated aggregate score

    public PlayerScore(String playerName, double netWpm, double grossWpm, double accuracy, 
                       int errors, int durationSeconds, String challengeTitle) {
        this.playerName = playerName == null || playerName.trim().isEmpty() ? "Anonymous" : playerName.trim();
        this.netWpm = Math.round(netWpm * 10.0) / 10.0;
        this.grossWpm = Math.round(grossWpm * 10.0) / 10.0;
        this.accuracy = Math.round(accuracy * 10.0) / 10.0;
        this.errors = errors;
        this.durationSeconds = durationSeconds;
        this.challengeTitle = challengeTitle != null ? challengeTitle : "Standard Challenge";
        this.formattedDate = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        // Score formula: NetWPM * (Accuracy / 100) * 10, bonus for speed
        this.score = (int) Math.round((this.netWpm * (this.accuracy / 100.0)) * 10);
    }

    public PlayerScore(String playerName, double netWpm, double grossWpm, double accuracy,
                       int errors, int durationSeconds, String challengeTitle, String formattedDate, int score) {
        this.playerName = playerName;
        this.netWpm = netWpm;
        this.grossWpm = grossWpm;
        this.accuracy = accuracy;
        this.errors = errors;
        this.durationSeconds = durationSeconds;
        this.challengeTitle = challengeTitle;
        this.formattedDate = formattedDate;
        this.score = score;
    }

    public int getRank() {
        return rank;
    }

    public void setRank(int rank) {
        this.rank = rank;
    }

    public String getPlayerName() {
        return playerName;
    }

    public double getNetWpm() {
        return netWpm;
    }

    public double getGrossWpm() {
        return grossWpm;
    }

    public double getAccuracy() {
        return accuracy;
    }

    public int getErrors() {
        return errors;
    }

    public int getDurationSeconds() {
        return durationSeconds;
    }

    public String getChallengeTitle() {
        return challengeTitle;
    }

    public String getFormattedDate() {
        return formattedDate;
    }

    public int getScore() {
        return score;
    }

    @Override
    public int compareTo(PlayerScore other) {
        // Natural ordering: highest net WPM first, then highest accuracy, then lowest errors
        int wpmCompare = Double.compare(other.netWpm, this.netWpm);
        if (wpmCompare != 0) return wpmCompare;
        int accCompare = Double.compare(other.accuracy, this.accuracy);
        if (accCompare != 0) return accCompare;
        return Integer.compare(this.errors, other.errors);
    }

    @Override
    public String toString() {
        return String.format("#%d %s - %.1f WPM (%.1f%% acc, %d err) [%d pts]", 
                             rank, playerName, netWpm, accuracy, errors, score);
    }
}

