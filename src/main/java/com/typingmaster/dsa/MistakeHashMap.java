package com.typingmaster.dsa;

import com.typingmaster.model.KeyStat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * HashMap Data Structure:
 * Explicitly used to track Character Frequency and Mistakes.
 * Implemented using separate chaining with linked list nodes in each bucket.
 * Automatically handles rehashing and collision resolution.
 */
public class MistakeHashMap<K, V> {

    public static class Entry<K, V> {
        final K key;
        V value;
        Entry<K, V> next;

        Entry(K key, V value, Entry<K, V> next) {
            this.key = key;
            this.value = value;
            this.next = next;
        }

        public K getKey() {
            return key;
        }

        public V getValue() {
            return value;
        }

        public void setValue(V value) {
            this.value = value;
        }
    }

    private Entry<K, V>[] table;
    private int size;
    private static final int INITIAL_CAPACITY = 31; // Prime number
    private static final float LOAD_FACTOR = 0.75f;

    @SuppressWarnings("unchecked")
    public MistakeHashMap() {
        this.table = new Entry[INITIAL_CAPACITY];
        this.size = 0;
    }

    private int hash(K key) {
        if (key == null) return 0;
        int h = key.hashCode();
        return Math.abs(h ^ (h >>> 16)) % table.length;
    }

    public void put(K key, V value) {
        if ((float) (size + 1) / table.length >= LOAD_FACTOR) {
            rehash();
        }

        int bucket = hash(key);
        Entry<K, V> curr = table[bucket];

        while (curr != null) {
            if ((key == null && curr.key == null) || (key != null && key.equals(curr.key))) {
                curr.value = value;
                return;
            }
            curr = curr.next;
        }

        Entry<K, V> newEntry = new Entry<>(key, value, table[bucket]);
        table[bucket] = newEntry;
        size++;
    }

    public V get(K key) {
        int bucket = hash(key);
        Entry<K, V> curr = table[bucket];
        while (curr != null) {
            if ((key == null && curr.key == null) || (key != null && key.equals(curr.key))) {
                return curr.value;
            }
            curr = curr.next;
        }
        return null;
    }

    public V getOrDefault(K key, V defaultValue) {
        V val = get(key);
        return val != null ? val : defaultValue;
    }

    public boolean containsKey(K key) {
        return get(key) != null;
    }

    public V remove(K key) {
        int bucket = hash(key);
        Entry<K, V> curr = table[bucket];
        Entry<K, V> prev = null;

        while (curr != null) {
            if ((key == null && curr.key == null) || (key != null && key.equals(curr.key))) {
                if (prev == null) {
                    table[bucket] = curr.next;
                } else {
                    prev.next = curr.next;
                }
                size--;
                return curr.value;
            }
            prev = curr;
            curr = curr.next;
        }
        return null;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public void clear() {
        for (int i = 0; i < table.length; i++) {
            table[i] = null;
        }
        size = 0;
    }

    public List<Entry<K, V>> entryList() {
        List<Entry<K, V>> list = new ArrayList<>(size);
        for (Entry<K, V> bucketHead : table) {
            Entry<K, V> curr = bucketHead;
            while (curr != null) {
                list.add(curr);
                curr = curr.next;
            }
        }
        return list;
    }

    public List<V> values() {
        List<V> list = new ArrayList<>(size);
        for (Entry<K, V> bucketHead : table) {
            Entry<K, V> curr = bucketHead;
            while (curr != null) {
                list.add(curr.value);
                curr = curr.next;
            }
        }
        return list;
    }

    @SuppressWarnings("unchecked")
    private void rehash() {
        int newCapacity = table.length * 2 + 1;
        Entry<K, V>[] oldTable = table;
        table = new Entry[newCapacity];
        size = 0;

        for (Entry<K, V> bucketHead : oldTable) {
            Entry<K, V> curr = bucketHead;
            while (curr != null) {
                put(curr.key, curr.value);
                curr = curr.next;
            }
        }
    }

    /**
     * Utility method specifically for Typing Master:
     * When values are KeyStat instances, returns the top N keys with the highest error rate.
     */
    public List<KeyStat> getTopProblemKeys(int limit) {
        List<KeyStat> stats = new ArrayList<>();
        for (V val : values()) {
            if (val instanceof KeyStat ks) {
                if (ks.getMistakes() > 0) {
                    stats.add(ks);
                }
            }
        }
        Collections.sort(stats);
        if (stats.size() > limit) {
            return stats.subList(0, limit);
        }
        return stats;
    }
}

