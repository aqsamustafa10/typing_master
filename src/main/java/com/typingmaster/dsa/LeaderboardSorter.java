package com.typingmaster.dsa;

import com.typingmaster.model.PlayerScore;
import java.util.Comparator;

/**
 * Sorting Algorithms Implementation:
 * Explicitly used to sort the Top Players Leaderboard.
 * Implements QuickSort and MergeSort from scratch.
 * Tracks algorithm operational metrics (comparisons, time taken).
 */
public class LeaderboardSorter {

    public enum SortCriteria {
        NET_WPM_DESC("Net WPM (High to Low)"),
        ACCURACY_DESC("Accuracy % (High to Low)"),
        SCORE_DESC("Score Points (High to Low)"),
        NAME_ASC("Player Name (A to Z)"),
        ERRORS_ASC("Fewest Mistakes");

        private final String label;

        SortCriteria(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public static class SortMetrics {
        public long comparisons = 0;
        public long swaps = 0;
        public long executionTimeNanos = 0;
        public String algorithmName = "";
    }

    /**
     * Get comparator based on criteria.
     */
    public static Comparator<PlayerScore> getComparator(SortCriteria criteria) {
        return switch (criteria) {
            case NET_WPM_DESC -> (a, b) -> Double.compare(b.getNetWpm(), a.getNetWpm());
            case ACCURACY_DESC -> (a, b) -> Double.compare(b.getAccuracy(), a.getAccuracy());
            case SCORE_DESC -> (a, b) -> Integer.compare(b.getScore(), a.getScore());
            case NAME_ASC -> (a, b) -> a.getPlayerName().compareToIgnoreCase(b.getPlayerName());
            case ERRORS_ASC -> (a, b) -> Integer.compare(a.getErrors(), b.getErrors());
        };
    }

    /**
     * QuickSort Algorithm implementation.
     */
    public static SortMetrics quickSort(PlayerScore[] array, Comparator<PlayerScore> comparator) {
        SortMetrics metrics = new SortMetrics();
        metrics.algorithmName = "QuickSort";
        if (array == null || array.length <= 1) return metrics;

        long start = System.nanoTime();
        quickSortHelper(array, 0, array.length - 1, comparator, metrics);
        metrics.executionTimeNanos = System.nanoTime() - start;

        // Reassign ranks
        for (int i = 0; i < array.length; i++) {
            array[i].setRank(i + 1);
        }
        return metrics;
    }

    private static void quickSortHelper(PlayerScore[] arr, int low, int high, 
                                        Comparator<PlayerScore> comp, SortMetrics metrics) {
        if (low < high) {
            int pi = partition(arr, low, high, comp, metrics);
            quickSortHelper(arr, low, pi - 1, comp, metrics);
            quickSortHelper(arr, pi + 1, high, comp, metrics);
        }
    }

    private static int partition(PlayerScore[] arr, int low, int high, 
                                  Comparator<PlayerScore> comp, SortMetrics metrics) {
        // Median-of-three pivot selection to prevent worst-case O(N^2)
        int mid = low + (high - low) / 2;
        if (compare(arr[mid], arr[low], comp, metrics) < 0) swap(arr, low, mid, metrics);
        if (compare(arr[high], arr[low], comp, metrics) < 0) swap(arr, low, high, metrics);
        if (compare(arr[high], arr[mid], comp, metrics) < 0) swap(arr, mid, high, metrics);

        PlayerScore pivot = arr[high];
        int i = low - 1;

        for (int j = low; j < high; j++) {
            if (compare(arr[j], pivot, comp, metrics) <= 0) {
                i++;
                swap(arr, i, j, metrics);
            }
        }
        swap(arr, i + 1, high, metrics);
        return i + 1;
    }

    /**
     * MergeSort Algorithm implementation.
     */
    public static SortMetrics mergeSort(PlayerScore[] array, Comparator<PlayerScore> comparator) {
        SortMetrics metrics = new SortMetrics();
        metrics.algorithmName = "MergeSort";
        if (array == null || array.length <= 1) return metrics;

        long start = System.nanoTime();
        PlayerScore[] temp = new PlayerScore[array.length];
        mergeSortHelper(array, temp, 0, array.length - 1, comparator, metrics);
        metrics.executionTimeNanos = System.nanoTime() - start;

        // Reassign ranks
        for (int i = 0; i < array.length; i++) {
            array[i].setRank(i + 1);
        }
        return metrics;
    }

    private static void mergeSortHelper(PlayerScore[] arr, PlayerScore[] temp, int left, int right,
                                        Comparator<PlayerScore> comp, SortMetrics metrics) {
        if (left < right) {
            int mid = left + (right - left) / 2;
            mergeSortHelper(arr, temp, left, mid, comp, metrics);
            mergeSortHelper(arr, temp, mid + 1, right, comp, metrics);
            merge(arr, temp, left, mid, right, comp, metrics);
        }
    }

    private static void merge(PlayerScore[] arr, PlayerScore[] temp, int left, int mid, int right,
                              Comparator<PlayerScore> comp, SortMetrics metrics) {
        System.arraycopy(arr, left, temp, left, right - left + 1);

        int i = left;
        int j = mid + 1;
        int k = left;

        while (i <= mid && j <= right) {
            if (compare(temp[i], temp[j], comp, metrics) <= 0) {
                arr[k++] = temp[i++];
            } else {
                arr[k++] = temp[j++];
            }
            metrics.swaps++;
        }

        while (i <= mid) {
            arr[k++] = temp[i++];
            metrics.swaps++;
        }
    }

    private static int compare(PlayerScore a, PlayerScore b, Comparator<PlayerScore> comp, SortMetrics metrics) {
        metrics.comparisons++;
        return comp.compare(a, b);
    }

    private static void swap(PlayerScore[] arr, int i, int j, SortMetrics metrics) {
        metrics.swaps++;
        PlayerScore temp = arr[i];
        arr[i] = arr[j];
        arr[j] = temp;
    }
}

