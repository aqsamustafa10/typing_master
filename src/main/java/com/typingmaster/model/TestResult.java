package com.typingmaster.model;

import java.util.List;

/**
 * Encapsulates the final results of a completed Typing Master test.
 */
public class TestResult {
    private final String challengeTitle;
    private final double grossWpm;
    private final double netWpm;
    private final double accuracy;
    private final int totalKeystrokes;
    private final int correctKeystrokes;
    private final int errorKeystrokes;
    private final double timeElapsedSeconds;
    private final List<KeyStat> problemKeys;
    private final String performanceRating;

    public TestResult(String challengeTitle, double grossWpm, double netWpm, double accuracy,
                      int totalKeystrokes, int correctKeystrokes, int errorKeystrokes,
                      double timeElapsedSeconds, List<KeyStat> problemKeys) {
        this.challengeTitle = challengeTitle;
        this.grossWpm = Math.round(grossWpm * 10.0) / 10.0;
        this.netWpm = Math.round(netWpm * 10.0) / 10.0;
        this.accuracy = Math.round(accuracy * 10.0) / 10.0;
        this.totalKeystrokes = totalKeystrokes;
        this.correctKeystrokes = correctKeystrokes;
        this.errorKeystrokes = errorKeystrokes;
        this.timeElapsedSeconds = timeElapsedSeconds;
        this.problemKeys = problemKeys;
        this.performanceRating = determineRating(this.netWpm, this.accuracy);
    }

    private String determineRating(double wpm, double acc) {
        if (wpm >= 80 && acc >= 96) return "Typing Master (Elite)";
        if (wpm >= 65 && acc >= 94) return "Professional Speed Typist";
        if (wpm >= 50 && acc >= 90) return "Fluent / Advanced";
        if (wpm >= 35 && acc >= 85) return "Intermediate Typist";
        if (wpm >= 20) return "Casual Typist";
        return "Beginner / Needs Practice";
    }

    public String getChallengeTitle() {
        return challengeTitle;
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

    public int getTotalKeystrokes() {
        return totalKeystrokes;
    }

    public int getCorrectKeystrokes() {
        return correctKeystrokes;
    }

    public int getErrorKeystrokes() {
        return errorKeystrokes;
    }

    public double getTimeElapsedSeconds() {
        return timeElapsedSeconds;
    }

    public List<KeyStat> getProblemKeys() {
        return problemKeys;
    }

    public String getPerformanceRating() {
        return performanceRating;
    }
}

