package com.typingmaster.dsa;

import com.typingmaster.model.PlayerScore;
import java.util.ArrayList;
import java.util.List;

/**
 * Binary Search Algorithm:
 * Explicitly used to search players in the sorted leaderboard in O(log N) time.
 * Supports:
 * 1. Searching by Player Name (case-insensitive) on name-sorted array.
 * 2. Searching by exact or closest Net WPM on WPM-sorted array.
 * 3. Searching by Score Points.
 * Captures step-by-step trace logs to demonstrate algorithm behavior in the UI.
 */
public class LeaderboardSearch {

    public static class SearchResult {
        private final boolean found;
        private final int index;
        private final PlayerScore score;
        private final int comparisons;
        private final List<String> steps;

        public SearchResult(boolean found, int index, PlayerScore score, int comparisons, List<String> steps) {
            this.found = found;
            this.index = index;
            this.score = score;
            this.comparisons = comparisons;
            this.steps = steps;
        }

        public boolean isFound() {
            return found;
        }

        public int getIndex() {
            return index;
        }

        public PlayerScore getScore() {
            return score;
        }

        public int getComparisons() {
            return comparisons;
        }

        public List<String> getSteps() {
            return steps;
        }
    }

    /**
     * Binary Search by Player Name (requires array sorted alphabetically by Player Name).
     */
    public static SearchResult searchByName(PlayerScore[] sortedArray, String targetName) {
        List<String> steps = new ArrayList<>();
        if (sortedArray == null || sortedArray.length == 0 || targetName == null || targetName.trim().isEmpty()) {
            steps.add("Search input or leaderboard array is empty.");
            return new SearchResult(false, -1, null, 0, steps);
        }

        String searchKey = targetName.trim().toLowerCase();
        int low = 0;
        int high = sortedArray.length - 1;
        int comparisons = 0;

        steps.add(String.format("Starting Binary Search for player: \"%s\" across %d entries", targetName, sortedArray.length));

        while (low <= high) {
            int mid = low + (high - low) / 2;
            comparisons++;
            PlayerScore midPlayer = sortedArray[mid];
            String midName = midPlayer.getPlayerName().toLowerCase();

            steps.add(String.format("Step %d: low=%d, high=%d -> mid=%d (\"%s\")", 
                                    comparisons, low, high, mid, midPlayer.getPlayerName()));

            int cmp = midName.compareTo(searchKey);
            if (cmp == 0) {
                steps.add(String.format("MATCH FOUND at index %d after %d comparisons (Rank #%d: %.1f WPM)", 
                                        mid, comparisons, midPlayer.getRank(), midPlayer.getNetWpm()));
                return new SearchResult(true, mid, midPlayer, comparisons, steps);
            } else if (cmp < 0) {
                steps.add(String.format("  \"%s\" < \"%s\" -> Search RIGHT half (low = %d)", midName, searchKey, mid + 1));
                low = mid + 1;
            } else {
                steps.add(String.format("  \"%s\" > \"%s\" -> Search LEFT half (high = %d)", midName, searchKey, mid - 1));
                high = mid - 1;
            }
        }

        steps.add(String.format("Player \"%s\" not found in leaderboard after %d comparisons.", targetName, comparisons));
        return new SearchResult(false, -1, null, comparisons, steps);
    }

    /**
     * Binary Search by Target Net WPM (requires array sorted descending by Net WPM).
     * Finds exact match or the closest player score.
     */
    public static SearchResult searchByWpm(PlayerScore[] sortedDescendingArray, double targetWpm) {
        List<String> steps = new ArrayList<>();
        if (sortedDescendingArray == null || sortedDescendingArray.length == 0) {
            steps.add("Leaderboard array is empty.");
            return new SearchResult(false, -1, null, 0, steps);
        }

        int low = 0;
        int high = sortedDescendingArray.length - 1;
        int comparisons = 0;
        int closestIdx = 0;
        double minDiff = Double.MAX_VALUE;

        steps.add(String.format("Starting Binary Search for WPM: %.1f across %d sorted entries (Descending)", 
                                targetWpm, sortedDescendingArray.length));

        while (low <= high) {
            int mid = low + (high - low) / 2;
            comparisons++;
            PlayerScore midPlayer = sortedDescendingArray[mid];
            double midWpm = midPlayer.getNetWpm();

            double diff = Math.abs(midWpm - targetWpm);
            if (diff < minDiff) {
                minDiff = diff;
                closestIdx = mid;
            }

            steps.add(String.format("Step %d: low=%d, high=%d -> mid=%d (%.1f WPM, %s)", 
                                    comparisons, low, high, mid, midWpm, midPlayer.getPlayerName()));

            if (Math.abs(midWpm - targetWpm) < 0.1) {
                steps.add(String.format("EXACT MATCH FOUND at index %d (Rank #%d: %s - %.1f WPM)", 
                                        mid, midPlayer.getRank(), midPlayer.getPlayerName(), midWpm));
                return new SearchResult(true, mid, midPlayer, comparisons, steps);
            } else if (midWpm < targetWpm) {
                // Since array is descending, smaller values are to the right -> look left
                steps.add(String.format("  %.1f WPM < Target %.1f -> Search LEFT half (high = %d)", midWpm, targetWpm, mid - 1));
                high = mid - 1;
            } else {
                steps.add(String.format("  %.1f WPM > Target %.1f -> Search RIGHT half (low = %d)", midWpm, targetWpm, mid + 1));
                low = mid + 1;
            }
        }

        PlayerScore closest = sortedDescendingArray[closestIdx];
        steps.add(String.format("Closest match at index %d: %s (%.1f WPM, diff: %.1f) after %d comparisons.", 
                                closestIdx, closest.getPlayerName(), closest.getNetWpm(), minDiff, comparisons));
        return new SearchResult(true, closestIdx, closest, comparisons, steps);
    }
}

