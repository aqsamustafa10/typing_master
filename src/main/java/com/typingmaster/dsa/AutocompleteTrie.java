package com.typingmaster.dsa;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Trie (Prefix Tree) Data Structure:
 * Explicitly used for Word Autocomplete in the typing game.
 * Stores words by prefixes, enabling ultra-fast O(K) prefix matching (where K is prefix length).
 * Returns ranked completion suggestions for live autocomplete pills in the UI.
 */
public class AutocompleteTrie {

    private static class TrieNode {
        TrieNode[] children = new TrieNode[128]; // ASCII characters
        boolean isEndOfWord = false;
        String word = null;
        int frequency = 0; // Usage frequency for ranking
    }

    private final TrieNode root;
    private int wordCount;

    public AutocompleteTrie() {
        this.root = new TrieNode();
        this.wordCount = 0;
    }

    /**
     * Insert a word into the Trie.
     */
    public void insert(String word) {
        if (word == null) return;
        String clean = cleanWord(word);
        if (clean.isEmpty()) return;

        TrieNode curr = root;
        for (int i = 0; i < clean.length(); i++) {
            char c = clean.charAt(i);
            if (c >= 128) continue; // Skip non-ascii

            if (curr.children[c] == null) {
                curr.children[c] = new TrieNode();
            }
            curr = curr.children[c];
        }

        if (!curr.isEndOfWord) {
            curr.isEndOfWord = true;
            wordCount++;
        }
        curr.word = clean;
        curr.frequency++;
    }

    /**
     * Search whether exact word exists in Trie.
     */
    public boolean search(String word) {
        if (word == null) return false;
        String clean = cleanWord(word);
        TrieNode node = findNode(clean);
        return node != null && node.isEndOfWord;
    }

    /**
     * Check if any word starts with prefix.
     */
    public boolean startsWith(String prefix) {
        if (prefix == null) return false;
        String clean = cleanWord(prefix);
        return findNode(clean) != null;
    }

    /**
     * Returns top ranked word suggestions matching the given prefix.
     */
    public List<String> getWordsWithPrefix(String prefix, int limit) {
        List<String> results = new ArrayList<>();
        if (prefix == null) return results;
        String clean = cleanWord(prefix);
        if (clean.isEmpty()) return results;

        TrieNode prefixNode = findNode(clean);
        if (prefixNode == null) {
            return results;
        }

        List<TrieNode> candidateNodes = new ArrayList<>();
        collectWords(prefixNode, candidateNodes);

        // Sort candidates by frequency descending, then by length ascending
        candidateNodes.sort((a, b) -> {
            if (b.frequency != a.frequency) {
                return Integer.compare(b.frequency, a.frequency);
            }
            return Integer.compare(a.word.length(), b.word.length());
        });

        for (int i = 0; i < Math.min(limit, candidateNodes.size()); i++) {
            results.add(candidateNodes.get(i).word);
        }
        return results;
    }

    private void collectWords(TrieNode node, List<TrieNode> collected) {
        if (node == null) return;
        if (node.isEndOfWord && node.word != null) {
            collected.add(node);
        }
        for (int i = 0; i < 128; i++) {
            if (node.children[i] != null) {
                collectWords(node.children[i], collected);
            }
        }
    }

    private TrieNode findNode(String str) {
        TrieNode curr = root;
        for (int i = 0; i < str.length(); i++) {
            char c = str.charAt(i);
            if (c >= 128 || curr.children[c] == null) {
                return null;
            }
            curr = curr.children[c];
        }
        return curr;
    }

    private String cleanWord(String word) {
        return word.trim().toLowerCase().replaceAll("[^a-z0-9]", "");
    }

    public int getWordCount() {
        return wordCount;
    }
}

