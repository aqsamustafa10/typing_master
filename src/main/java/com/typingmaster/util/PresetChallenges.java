package com.typingmaster.util;

import com.typingmaster.model.TypingChallenge;
import java.util.ArrayList;
import java.util.List;

/**
 * Built-in Library of typing challenge paragraphs.
 * Loaded into the ChallengeQueue upon application start.
 */
public class PresetChallenges {

    public static List<TypingChallenge> getDefaults() {
        List<TypingChallenge> list = new ArrayList<>();

        list.add(new TypingChallenge(
            "tech_01",
            "The Power of Algorithms",
            "Computer Science",
            "Medium",
            "Algorithms are the foundation of modern computing and artificial intelligence. " +
            "From binary search to dynamic programming, choosing the right data structure allows software " +
            "to process millions of operations in milliseconds. Mastering the art of typing code accurately " +
            "and swiftly empowers developers to translate creative ideas into executable programs with precision.",
            60
        ));

        list.add(new TypingChallenge(
            "speed_02",
            "Speed and Accuracy in Typing",
            "Typing Master Classics",
            "Easy",
            "Touch typing is a valuable skill that enhances productivity and cognitive flow. " +
            "By keeping your fingers anchored on the home row keys, you train muscle memory to find " +
            "every character without looking down at the keyboard. High accuracy is always more important " +
            "than pure speed, because fixing mistakes consumes more time than typing carefully from the start.",
            60
        ));

        list.add(new TypingChallenge(
            "space_03",
            "Journey to the Stars",
            "Science & Space",
            "Medium",
            "Space exploration pushes humanity beyond the boundaries of our blue planet. Robotic rovers " +
            "traverse the red sands of Mars, while deep space telescopes capture light that traveled billions " +
            "of years across the cosmic void. The quest to discover new worlds unites scientists, engineers, " +
            "and dreamers across every continent.",
            60
        ));

        list.add(new TypingChallenge(
            "dsa_04",
            "Data Structures in Motion",
            "Computer Science",
            "Hard",
            "An array provides instantaneous random access, while stacks and queues govern sequential execution. " +
            "Hash tables deliver rapid key-value retrieval through intelligent hashing functions, and prefix trees " +
            "enable seamless word autocompletion. Sorting routines like QuickSort and MergeSort organize vast datasets " +
            "so binary search can locate target values in logarithmic time.",
            60
        ));

        list.add(new TypingChallenge(
            "quote_05",
            "Innovations That Changed the World",
            "History & Tech",
            "Medium",
            "The development of the personal computer and the internet revolutionized how human knowledge " +
            "is created, stored, and shared. Today, billions of interconnected devices exchange information " +
            "instantly across global networks, unlocking unprecedented collaboration and digital creativity.",
            60
        ));

        list.add(new TypingChallenge(
            "sprint_06",
            "Sixty-Second Quick Sprint",
            "Speed Sprint",
            "Easy",
            "The quick brown fox jumps over the lazy dog. Swift rivers flow towards the boundless sea while " +
            "bright stars illuminate the quiet night. Practice every single day to elevate your typing speed, " +
            "maintain steady rhythmic keystrokes, and achieve top placement on the global leaderboard.",
            60
        ));

        return list;
    }
}

