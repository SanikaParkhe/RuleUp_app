package com.sanika.ruleup.data;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Arrays;
import java.util.List;

public class RuleManager {

    private static final String PREFS_NAME = "RulePrefs";

    private final SharedPreferences prefs;
    private final List<String> rules;

    public RuleManager(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.rules = Arrays.asList(
                "Follow Traffic Signals",
                "No Littering",
                "Wear Helmet",
                "Use Zebra Crossing"
        );
    }

    public int getFollowedCount() {
        int followedCount = 0;
        for (String rule : rules) {
            if (prefs.getBoolean(rule, false)) {
                followedCount++;
            }
        }
        return followedCount;
    }

    public int getScore() {
        if (rules.isEmpty()) {
            return 0;
        }
        int followedCount = getFollowedCount();
        int totalRules = rules.size();
        int completionScore = (followedCount * 100) / totalRules;

        int streak = getStreak();
        int streakScore = calculateStreakBonus(streak);

        double finalScore = (0.6 * completionScore) + streakScore;
        if (finalScore > 100) {
            finalScore = 100;
        }

        return (int) Math.round(finalScore);
    }

    public int getStreakBonus() {
        int streak = getStreak();
        return calculateStreakBonus(streak);
    }

    public int getTotalRulesCount() {
        return rules.size();
    }

    public String getStrongestHabit() {
        String strongest = "No data yet";
        for (String rule : rules) {
            if (prefs.getBoolean(rule, false)) {
                strongest = rule;
            }
        }
        return strongest;
    }

    public String getWeakestHabit() {
        String weakest = "No data yet";
        for (String rule : rules) {
            if (!prefs.getBoolean(rule, false)) {
                weakest = rule;
            }
        }
        return weakest;
    }

    public int getStreak() {
        return prefs.getInt("streak", 0);
    }

    public String getScoreTier() {
        int score = getScore();
        if (score <= 40) {
            return "Bronze";
        } else if (score <= 75) {
            return "Silver";
        } else {
            return "Gold";
        }
    }

    private int calculateStreakBonus(int streak) {
        if (streak >= 10) {
            return 40;
        } else if (streak >= 6) {
            return 35;
        } else if (streak >= 3) {
            return 25;
        } else if (streak >= 1) {
            return 10;
        } else {
            return 0;
        }
    }
}

