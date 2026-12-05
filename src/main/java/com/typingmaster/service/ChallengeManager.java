package com.typingmaster.service;

import com.typingmaster.dsa.ChallengeQueue;
import com.typingmaster.model.TypingChallenge;
import com.typingmaster.util.PresetChallenges;

import java.util.ArrayList;
import java.util.List;

/**
 * Manages the ChallengeQueue (FIFO) of upcoming typing challenges.
 */
public class ChallengeManager {
    private final ChallengeQueue<TypingChallenge> queue;
    private TypingChallenge currentChallenge;

    public ChallengeManager() {
        this.queue = new ChallengeQueue<>();
        reloadDefaultQueue();
    }

    public void reloadDefaultQueue() {
        queue.clear();
        List<TypingChallenge> defaults = PresetChallenges.getDefaults();
        for (TypingChallenge ch : defaults) {
            queue.enqueue(ch);
        }
        if (!queue.isEmpty()) {
            currentChallenge = queue.dequeue();
        }
    }

    public TypingChallenge getCurrentChallenge() {
        if (currentChallenge == null && !queue.isEmpty()) {
            currentChallenge = queue.dequeue();
        }
        return currentChallenge;
    }

    public void setCurrentChallenge(TypingChallenge challenge) {
        this.currentChallenge = challenge;
    }

    public TypingChallenge advanceToNextChallenge() {
        if (!queue.isEmpty()) {
            currentChallenge = queue.dequeue();
        } else {
            // If queue exhausted, re-fill with defaults so user never runs out
            reloadDefaultQueue();
        }
        return currentChallenge;
    }

    public void enqueueChallenge(TypingChallenge challenge) {
        if (challenge != null) {
            queue.enqueue(challenge);
            if (currentChallenge == null) {
                currentChallenge = queue.dequeue();
            }
        }
    }

    public List<TypingChallenge> getUpcomingQueueList() {
        TypingChallenge[] arr = queue.toArray(new TypingChallenge[0]);
        List<TypingChallenge> list = new ArrayList<>();
        for (TypingChallenge ch : arr) {
            if (ch != null) list.add(ch);
        }
        return list;
    }

    public int getQueueSize() {
        return queue.size();
    }

    public boolean hasMoreChallenges() {
        return !queue.isEmpty();
    }
}

