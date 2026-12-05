package com.typingmaster.multiplayer;

/**
 * Tracks the real-time or final state of a player in a 1v1 multiplayer match.
 */
public class BattlePlayerStats {
    private String playerName;
    private boolean isHost;
    private int cursorIndex;
    private int totalCharacters;
    private double progressPercent;
    private double grossWpm;
    private double netWpm;
    private double accuracy;
    private int errors;
    private boolean isFinished;
    private double timeElapsed;
    private int score;

    public BattlePlayerStats(String playerName, boolean isHost) {
        this.playerName = playerName;
        this.isHost = isHost;
        this.progressPercent = 0.0;
        this.accuracy = 100.0;
        this.isFinished = false;
    }

    public synchronized void updateProgress(int cursorIndex, int totalCharacters, double grossWpm, double netWpm, double accuracy, int errors) {
        this.cursorIndex = cursorIndex;
        this.totalCharacters = totalCharacters;
        this.progressPercent = totalCharacters > 0 ? Math.min(100.0, (cursorIndex * 100.0) / totalCharacters) : 0.0;
        this.grossWpm = grossWpm;
        this.netWpm = netWpm;
        this.accuracy = accuracy;
        this.errors = errors;
    }

    public synchronized void setFinished(double netWpm, double grossWpm, double accuracy, int errors, double timeElapsed, int score) {
        this.isFinished = true;
        this.progressPercent = 100.0;
        this.netWpm = netWpm;
        this.grossWpm = grossWpm;
        this.accuracy = accuracy;
        this.errors = errors;
        this.timeElapsed = timeElapsed;
        this.score = score;
    }

    public String getPlayerName() {
        return playerName;
    }

    public void setPlayerName(String playerName) {
        this.playerName = playerName;
    }

    public boolean isHost() {
        return isHost;
    }

    public int getCursorIndex() {
        return cursorIndex;
    }

    public int getTotalCharacters() {
        return totalCharacters;
    }

    public double getProgressPercent() {
        return progressPercent;
    }

    public double getGrossWpm() {
        return grossWpm;
    }

    public double getNetWpm() {
        return netWpm;
    }

    public double getAccuracy() {
        return accuracy;
    }

    public int getErrors() {
        return errors;
    }

    public boolean isFinished() {
        return isFinished;
    }

    public double getTimeElapsed() {
        return timeElapsed;
    }

    public int getScore() {
        return score;
    }
}
