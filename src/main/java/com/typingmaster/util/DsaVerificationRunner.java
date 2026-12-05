package com.typingmaster.util;

import com.typingmaster.dsa.*;
import com.typingmaster.model.KeyStat;
import com.typingmaster.model.PlayerScore;
import com.typingmaster.model.TypingAction;
import com.typingmaster.model.TypingChallenge;

import java.util.Comparator;
import java.util.List;

/**
 * Standalone DSA Verification Test Runner:
 * Programmatically validates all 8 Data Structures and Algorithms without external test dependencies.
 */
public class DsaVerificationRunner {

    private static int testsPassed = 0;
    private static int totalTests = 0;

    public static void main(String[] args) {
        System.out.println("==========================================================");
        System.out.println("  TYPING MASTER CHALLENGE - DSA VERIFICATION SUITE");
        System.out.println("==========================================================");

        testArray();
        testStringMatching();
        testStack();
        testQueue();
        testHashMap();
        testTrie();
        testSorting();
        testBinarySearch();

        System.out.println("==========================================================");
        System.out.println(String.format("  RESULT: %d / %d DSA Tests Passed Successfully!", testsPassed, totalTests));
        System.out.println("==========================================================");
    }

    private static void assertTrue(String testName, boolean condition, String detail) {
        totalTests++;
        if (condition) {
            testsPassed++;
            System.out.println("  [PASS] " + testName + " - " + detail);
        } else {
            System.err.println("  [FAIL] " + testName + " - " + detail);
        }
    }

    private static void testArray() {
        System.out.println("\n[1] Testing Array (CustomArray):");
        CustomArray<Character> chars = new CustomArray<>();
        String sample = "TypingMaster";
        for (char c : sample.toCharArray()) chars.add(c);

        assertTrue("Array Size", chars.size() == 12, "Stored 12 characters");
        assertTrue("Array Index 0", chars.get(0) == 'T', "O(1) access index 0 == 'T'");
        assertTrue("Array Index 11", chars.get(11) == 'r', "O(1) access index 11 == 'r'");
    }

    private static void testStringMatching() {
        System.out.println("\n[2] Testing String Matching (StringMatcher):");
        assertTrue("Exact Match", StringMatcher.isMatch('a', 'a'), "'a' matches 'a'");
        assertTrue("Mismatch Detection", !StringMatcher.isMatch('a', 'x'), "'a' != 'x'");

        int kmpPos = StringMatcher.kmpSearch("Data Structures and Algorithms", "Algorithms");
        assertTrue("KMP Substring Match", kmpPos == 20, "KMP found 'Algorithms' at index 20");

        int lev = StringMatcher.levenshteinDistance("kitten", "sitting");
        assertTrue("Levenshtein Distance", lev == 3, "Levenshtein distance('kitten', 'sitting') == 3");

        double grossWpm = StringMatcher.calculateGrossWpm(150, 60);
        assertTrue("Gross WPM Formula", Math.abs(grossWpm - 30.0) < 0.1, "150 keystrokes / 60s == 30.0 WPM");

        double netWpm = StringMatcher.calculateNetWpm(150, 2, 60);
        assertTrue("Net WPM Formula", Math.abs(netWpm - 28.0) < 0.1, "30 WPM - 2 errors == 28.0 Net WPM");
    }

    private static void testStack() {
        System.out.println("\n[3] Testing Stack (TypingStack):");
        TypingStack<TypingAction> stack = new TypingStack<>();
        stack.push(new TypingAction(0, 'A', 'A', false));
        stack.push(new TypingAction(1, 'w', 'b', true));

        assertTrue("Stack Size", stack.size() == 2, "Pushed 2 keystrokes");
        TypingAction undone = stack.pop();
        assertTrue("Undo Pop Action", undone.getIndex() == 1 && undone.wasMistake(), "Popped top mistake action");
        assertTrue("Stack Size After Undo", stack.size() == 1, "Stack depth reduced to 1");
    }

    private static void testQueue() {
        System.out.println("\n[4] Testing Queue (ChallengeQueue):");
        ChallengeQueue<TypingChallenge> queue = new ChallengeQueue<>();
        TypingChallenge c1 = new TypingChallenge("1", "Level 1", "Beginner", "Easy", "Text 1", 60);
        TypingChallenge c2 = new TypingChallenge("2", "Level 2", "Intermediate", "Medium", "Text 2", 60);

        queue.enqueue(c1);
        queue.enqueue(c2);
        assertTrue("Queue Enqueue", queue.size() == 2, "Enqueued 2 challenges");
        assertTrue("FIFO Peek", "Level 1".equals(queue.peek().getTitle()), "Peek returned Level 1");

        TypingChallenge d1 = queue.dequeue();
        assertTrue("FIFO Dequeue", "Level 1".equals(d1.getTitle()), "First in was first out (Level 1)");
        assertTrue("Queue Remaining", queue.size() == 1, "1 challenge remains in queue");
    }

    private static void testHashMap() {
        System.out.println("\n[5] Testing HashMap (MistakeHashMap):");
        MistakeHashMap<Character, KeyStat> map = new MistakeHashMap<>();
        KeyStat kE = new KeyStat('e');
        kE.recordAttempt(false);
        kE.recordAttempt(true); // 1 error

        KeyStat kR = new KeyStat('r');
        kR.recordAttempt(true);
        kR.recordAttempt(true); // 2 errors

        map.put('e', kE);
        map.put('r', kR);

        assertTrue("HashMap Put/Get", map.size() == 2, "Stored 2 key stats");
        assertTrue("Collision & Stat Check", map.get('r').getMistakes() == 2, "'r' has 2 mistakes");

        List<KeyStat> problemKeys = map.getTopProblemKeys(1);
        assertTrue("Problem Keys Ranking", !problemKeys.isEmpty() && problemKeys.get(0).getCharacter() == 'r',
                "Identified 'r' as top problem key");
    }

    private static void testTrie() {
        System.out.println("\n[6] Testing Trie (AutocompleteTrie):");
        AutocompleteTrie trie = new AutocompleteTrie();
        trie.insert("algorithm");
        trie.insert("algebra");
        trie.insert("array");
        trie.insert("apple");

        assertTrue("Trie Search Word", trie.search("algorithm"), "Exact word 'algorithm' found");
        assertTrue("Trie StartsWith", trie.startsWith("al"), "Prefix 'al' recognized");

        List<String> sugs = trie.getWordsWithPrefix("al", 5);
        assertTrue("Trie Suggestions", sugs.size() == 2 && sugs.contains("algorithm") && sugs.contains("algebra"),
                "Returned completions: " + sugs);
    }

    private static void testSorting() {
        System.out.println("\n[7] Testing Sorting (QuickSort & MergeSort):");
        PlayerScore[] arr = new PlayerScore[]{
            new PlayerScore("Bob", 40.0, 45.0, 90.0, 5, 60, "T1"),
            new PlayerScore("Alice", 95.0, 98.0, 98.0, 1, 60, "T2"),
            new PlayerScore("Charlie", 70.0, 75.0, 95.0, 2, 60, "T3")
        };

        Comparator<PlayerScore> comp = LeaderboardSorter.getComparator(LeaderboardSorter.SortCriteria.NET_WPM_DESC);
        LeaderboardSorter.SortMetrics qm = LeaderboardSorter.quickSort(arr, comp);
        assertTrue("QuickSort Order", "Alice".equals(arr[0].getPlayerName()) && "Bob".equals(arr[2].getPlayerName()),
                "Sorted 3 players descending by WPM (#1: Alice 95 WPM, #3: Bob 40 WPM)");
        assertTrue("QuickSort Comparisons", qm.comparisons > 0, "Telemetry tracked " + qm.comparisons + " comparisons");

        PlayerScore[] arr2 = new PlayerScore[]{
            new PlayerScore("David", 50.0, 55.0, 92.0, 3, 60, "T1"),
            new PlayerScore("Zara", 88.0, 90.0, 97.0, 1, 60, "T2")
        };
        LeaderboardSorter.SortMetrics mm = LeaderboardSorter.mergeSort(arr2, comp);
        assertTrue("MergeSort Order", "Zara".equals(arr2[0].getPlayerName()), "MergeSort placed Zara at #1");
    }

    private static void testBinarySearch() {
        System.out.println("\n[8] Testing Binary Search (LeaderboardSearch):");
        PlayerScore[] descendingScores = new PlayerScore[]{
            new PlayerScore("Alice", 95.0, 98.0, 98.0, 1, 60, "T2"),
            new PlayerScore("Charlie", 70.0, 75.0, 95.0, 2, 60, "T3"),
            new PlayerScore("David", 50.0, 55.0, 92.0, 3, 60, "T1"),
            new PlayerScore("Bob", 40.0, 45.0, 90.0, 5, 60, "T1")
        };

        LeaderboardSearch.SearchResult resWpm = LeaderboardSearch.searchByWpm(descendingScores, 70.0);
        assertTrue("Binary Search By WPM", resWpm.isFound() && "Charlie".equals(resWpm.getScore().getPlayerName()),
                "Found Charlie (70.0 WPM) in O(log N) steps (" + resWpm.getComparisons() + " comparisons)");

        PlayerScore[] alphabetical = new PlayerScore[]{
            new PlayerScore("Alice", 95.0, 98.0, 98.0, 1, 60, "T2"),
            new PlayerScore("Bob", 40.0, 45.0, 90.0, 5, 60, "T1"),
            new PlayerScore("Charlie", 70.0, 75.0, 95.0, 2, 60, "T3"),
            new PlayerScore("David", 50.0, 55.0, 92.0, 3, 60, "T1")
        };

        LeaderboardSearch.SearchResult resName = LeaderboardSearch.searchByName(alphabetical, "Bob");
        assertTrue("Binary Search By Name", resName.isFound() && "Bob".equals(resName.getScore().getPlayerName()),
                "Found Bob in O(log N) steps (" + resName.getComparisons() + " comparisons)");
    }
}

