package com.typingmaster.dsa;

/**
 * String Matching & Text Comparison Algorithm:
 * 1. Character-by-character comparison of target text vs typed text.
 * 2. Levenshtein Distance (Dynamic Programming) to assess word similarity & typo gravity.
 * 3. Knuth-Morris-Pratt (KMP) pattern matching algorithm to locate prefixes or patterns.
 * 4. Typing metrics calculation: Gross WPM, Net WPM, and Accuracy %.
 */
public class StringMatcher {

    /**
     * Character-level comparison result for each character in the paragraph.
     */
    public enum MatchStatus {
        PENDING,
        CORRECT,
        INCORRECT,
        EXTRA
    }

    /**
     * Compare a single typed character with the expected character.
     * Case-sensitive or tolerant based on strictMode.
     */
    public static boolean isMatch(char expected, char typed) {
        return expected == typed;
    }

    /**
     * Compares an entire typed string against the original target text character by character.
     * Fills an array of MatchStatus.
     */
    public static MatchStatus[] compareFullText(String original, String typed) {
        if (original == null) original = "";
        if (typed == null) typed = "";

        int origLen = original.length();
        int typedLen = typed.length();
        MatchStatus[] statuses = new MatchStatus[origLen];

        for (int i = 0; i < origLen; i++) {
            if (i < typedLen) {
                if (original.charAt(i) == typed.charAt(i)) {
                    statuses[i] = MatchStatus.CORRECT;
                } else {
                    statuses[i] = MatchStatus.INCORRECT;
                }
            } else {
                statuses[i] = MatchStatus.PENDING;
            }
        }
        return statuses;
    }

    /**
     * Knuth-Morris-Pratt (KMP) String Matching Algorithm:
     * Precomputes the longest prefix suffix (LPS) array and finds pattern occurrences in O(N + M).
     */
    public static int kmpSearch(String text, String pattern) {
        if (text == null || pattern == null || pattern.isEmpty() || pattern.length() > text.length()) {
            return -1;
        }

        int[] lps = computeLPSArray(pattern);
        int i = 0; // index for text
        int j = 0; // index for pattern

        while (i < text.length()) {
            if (pattern.charAt(j) == text.charAt(i)) {
                j++;
                i++;
            }
            if (j == pattern.length()) {
                return i - j; // Match found at index (i - j)
            } else if (i < text.length() && pattern.charAt(j) != text.charAt(i)) {
                if (j != 0) {
                    j = lps[j - 1];
                } else {
                    i++;
                }
            }
        }
        return -1;
    }

    private static int[] computeLPSArray(String pattern) {
        int m = pattern.length();
        int[] lps = new int[m];
        int len = 0;
        int i = 1;
        lps[0] = 0;

        while (i < m) {
            if (pattern.charAt(i) == pattern.charAt(len)) {
                len++;
                lps[i] = len;
                i++;
            } else {
                if (len != 0) {
                    len = lps[len - 1];
                } else {
                    lps[i] = 0;
                    i++;
                }
            }
        }
        return lps;
    }

    /**
     * Levenshtein Distance (Edit Distance):
     * Dynamic Programming approach to calculate minimum operations (insert, delete, substitute)
     * required to transform word1 into word2. Used for grading word typos.
     */
    public static int levenshteinDistance(String word1, String word2) {
        if (word1 == null) word1 = "";
        if (word2 == null) word2 = "";

        int m = word1.length();
        int n = word2.length();
        int[][] dp = new int[m + 1][n + 1];

        for (int i = 0; i <= m; i++) dp[i][0] = i;
        for (int j = 0; j <= n; j++) dp[0][j] = j;

        for (int i = 1; i <= m; i++) {
            for (int j = 1; j <= n; j++) {
                if (word1.charAt(i - 1) == word2.charAt(j - 1)) {
                    dp[i][j] = dp[i - 1][j - 1];
                } else {
                    int insertOp = dp[i][j - 1];
                    int deleteOp = dp[i - 1][j];
                    int substituteOp = dp[i - 1][j - 1];
                    dp[i][j] = 1 + Math.min(insertOp, Math.min(deleteOp, substituteOp));
                }
            }
        }
        return dp[m][n];
    }

    /**
     * Standard Typing Master formula for Gross WPM:
     * 1 standard word = 5 keystrokes.
     * Gross WPM = (Total Keystrokes / 5.0) / Time (Minutes).
     */
    public static double calculateGrossWpm(int totalKeystrokes, double secondsElapsed) {
        if (secondsElapsed <= 0.5) return 0.0;
        double minutes = secondsElapsed / 60.0;
        double words = totalKeystrokes / 5.0;
        return Math.max(0.0, words / minutes);
    }

    /**
     * Standard Typing Master formula for Net WPM:
     * Net WPM = Gross WPM - (Uncorrected Errors / Time (Minutes)).
     */
    public static double calculateNetWpm(int totalKeystrokes, int errors, double secondsElapsed) {
        if (secondsElapsed <= 0.5) return 0.0;
        double minutes = secondsElapsed / 60.0;
        double grossWpm = calculateGrossWpm(totalKeystrokes, secondsElapsed);
        double errorPenalty = errors / minutes;
        return Math.max(0.0, grossWpm - errorPenalty);
    }

    /**
     * Accuracy percentage:
     * Accuracy = ((Total Keystrokes - Errors) / Total Keystrokes) * 100%.
     */
    public static double calculateAccuracy(int totalKeystrokes, int errors) {
        if (totalKeystrokes <= 0) return 100.0;
        int correct = Math.max(0, totalKeystrokes - errors);
        return (correct * 100.0) / totalKeystrokes;
    }
}

