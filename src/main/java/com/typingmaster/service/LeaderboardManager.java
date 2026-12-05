package com.typingmaster.service;

import com.typingmaster.dsa.LeaderboardSearch;
import com.typingmaster.dsa.LeaderboardSorter;
import com.typingmaster.model.PlayerScore;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Manages leaderboard records, persistence, Sorting (QuickSort / MergeSort),
 * and Binary Search lookups.
 */
public class LeaderboardManager {
    private static final String DATA_FILE = "leaderboard_scores.csv";
    private final List<PlayerScore> scoresList;
    private LeaderboardSorter.SortCriteria currentCriteria;
    private LeaderboardSorter.SortMetrics lastSortMetrics;

    public LeaderboardManager() {
        this.scoresList = new ArrayList<>();
        this.currentCriteria = LeaderboardSorter.SortCriteria.NET_WPM_DESC;
        loadScores();
        if (scoresList.isEmpty()) {
            seedDefaultScores();
            saveScores();
        }
        applyQuickSort(LeaderboardSorter.SortCriteria.NET_WPM_DESC);
    }

    private void seedDefaultScores() {
        scoresList.add(new PlayerScore("Alex Mercer", 92.5, 94.0, 98.4, 2, 60, "The Power of Algorithms", "2026-11-10 14:20", 910));
        scoresList.add(new PlayerScore("Sara Connor", 85.0, 87.2, 97.5, 3, 60, "Journey to the Stars", "2026-11-12 11:15", 828));
        scoresList.add(new PlayerScore("John Wick", 78.4, 80.0, 98.0, 2, 60, "Data Structures in Motion", "2026-11-14 18:30", 768));
        scoresList.add(new PlayerScore("Elena Rostova", 72.0, 75.5, 95.3, 5, 60, "Speed and Accuracy in Typing", "2026-11-15 09:45", 686));
        scoresList.add(new PlayerScore("David Miller", 65.2, 69.0, 94.5, 6, 60, "The Power of Algorithms", "2026-11-15 16:10", 616));
        scoresList.add(new PlayerScore("Fatima Zahra", 61.8, 64.0, 96.5, 3, 60, "Sixty-Second Quick Sprint", "2026-11-16 13:00", 596));
        scoresList.add(new PlayerScore("Bilal Ahmed", 55.4, 58.0, 95.5, 4, 60, "Innovations That Changed the World", "2026-11-16 19:22", 529));
        scoresList.add(new PlayerScore("Chloe Vance", 48.0, 52.0, 92.3, 7, 60, "Speed and Accuracy in Typing", "2026-11-17 10:05", 443));
        scoresList.add(new PlayerScore("Bruce Wayne", 42.5, 46.0, 92.0, 8, 60, "Journey to the Stars", "2026-11-17 21:40", 391));
        scoresList.add(new PlayerScore("Peter Parker", 36.0, 40.0, 90.0, 9, 60, "Sixty-Second Quick Sprint", "2026-11-18 12:15", 324));
    }

    public synchronized void addScore(PlayerScore score) {
        if (score == null) return;
        scoresList.add(score);
        // Automatically re-sort using QuickSort on current criteria
        applyQuickSort(currentCriteria);
        saveScores();
    }

    /**
     * Executes QuickSort on leaderboard entries using selected criteria.
     */
    public synchronized LeaderboardSorter.SortMetrics applyQuickSort(LeaderboardSorter.SortCriteria criteria) {
        this.currentCriteria = criteria;
        PlayerScore[] arr = scoresList.toArray(new PlayerScore[0]);
        Comparator<PlayerScore> comp = LeaderboardSorter.getComparator(criteria);
        lastSortMetrics = LeaderboardSorter.quickSort(arr, comp);
        scoresList.clear();
        scoresList.addAll(Arrays.asList(arr));
        return lastSortMetrics;
    }

    /**
     * Executes MergeSort on leaderboard entries using selected criteria.
     */
    public synchronized LeaderboardSorter.SortMetrics applyMergeSort(LeaderboardSorter.SortCriteria criteria) {
        this.currentCriteria = criteria;
        PlayerScore[] arr = scoresList.toArray(new PlayerScore[0]);
        Comparator<PlayerScore> comp = LeaderboardSorter.getComparator(criteria);
        lastSortMetrics = LeaderboardSorter.mergeSort(arr, comp);
        scoresList.clear();
        scoresList.addAll(Arrays.asList(arr));
        return lastSortMetrics;
    }

    /**
     * Executes Binary Search by Player Name.
     * To guarantee binary search correctness, temporarily sorts by Name if needed.
     */
    public synchronized LeaderboardSearch.SearchResult searchByName(String name) {
        // Must sort by Name ascending for binary search
        applyQuickSort(LeaderboardSorter.SortCriteria.NAME_ASC);
        PlayerScore[] arr = scoresList.toArray(new PlayerScore[0]);
        return LeaderboardSearch.searchByName(arr, name);
    }

    /**
     * Executes Binary Search by Target Net WPM.
     * Requires array to be sorted descending by Net WPM.
     */
    public synchronized LeaderboardSearch.SearchResult searchByWpm(double targetWpm) {
        applyQuickSort(LeaderboardSorter.SortCriteria.NET_WPM_DESC);
        PlayerScore[] arr = scoresList.toArray(new PlayerScore[0]);
        return LeaderboardSearch.searchByWpm(arr, targetWpm);
    }

    public synchronized List<PlayerScore> getAllScores() {
        return new ArrayList<>(scoresList);
    }

    public LeaderboardSorter.SortCriteria getCurrentCriteria() {
        return currentCriteria;
    }

    public LeaderboardSorter.SortMetrics getLastSortMetrics() {
        return lastSortMetrics;
    }

    private void saveScores() {
        try (PrintWriter writer = new PrintWriter(new OutputStreamWriter(
                new FileOutputStream(DATA_FILE), StandardCharsets.UTF_8))) {
            for (PlayerScore s : scoresList) {
                writer.println(String.format("%s,%f,%f,%f,%d,%d,%s,%s,%d",
                        escapeCsv(s.getPlayerName()), s.getNetWpm(), s.getGrossWpm(),
                        s.getAccuracy(), s.getErrors(), s.getDurationSeconds(),
                        escapeCsv(s.getChallengeTitle()), escapeCsv(s.getFormattedDate()), s.getScore()));
            }
        } catch (IOException ignored) {}
    }

    private void loadScores() {
        File file = new File(DATA_FILE);
        if (!file.exists()) return;

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                String[] parts = line.split(",", -1);
                if (parts.length >= 9) {
                    try {
                        String name = unescapeCsv(parts[0]);
                        double netWpm = Double.parseDouble(parts[1]);
                        double grossWpm = Double.parseDouble(parts[2]);
                        double accuracy = Double.parseDouble(parts[3]);
                        int errors = Integer.parseInt(parts[4]);
                        int duration = Integer.parseInt(parts[5]);
                        String title = unescapeCsv(parts[6]);
                        String date = unescapeCsv(parts[7]);
                        int score = Integer.parseInt(parts[8]);
                        scoresList.add(new PlayerScore(name, netWpm, grossWpm, accuracy, errors, duration, title, date, score));
                    } catch (Exception ignored) {}
                }
            }
        } catch (IOException ignored) {}
    }

    private String escapeCsv(String str) {
        if (str == null) return "";
        return str.replace(",", ";");
    }

    private String unescapeCsv(String str) {
        if (str == null) return "";
        return str.replace(";", ",");
    }
}

