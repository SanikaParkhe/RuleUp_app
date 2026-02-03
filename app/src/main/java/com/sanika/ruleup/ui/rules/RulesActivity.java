package com.sanika.ruleup.ui.rules;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.LinearLayout;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.sanika.ruleup.R;
import com.sanika.ruleup.model.Rule;
import com.sanika.ruleup.ui.dashboard.DashboardActivity;
import com.sanika.ruleup.ui.learn.LearnActivity;
import com.sanika.ruleup.ui.profile.ProfileActivity;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class RulesActivity extends AppCompatActivity {

    RecyclerView recyclerRules;
    List<Rule> ruleList;
    SharedPreferences prefs;
    RuleAdapter adapter;

    LinearLayout btnDashboard, btnLearn, btnProfile, btnRules;

    String[] rules = {
            "Follow Traffic Signals",
            "No Littering",
            "Wear Helmet",
            "Use Zebra Crossing"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_rules);

        recyclerRules = findViewById(R.id.recyclerRules);
        prefs = getSharedPreferences("RulePrefs", MODE_PRIVATE);

        // Bottom nav
        btnDashboard = findViewById(R.id.btnDashboard);
        btnLearn = findViewById(R.id.btnLearn);
        btnProfile = findViewById(R.id.btnProfile);
        btnRules = findViewById(R.id.btnRules); // current tab

        btnDashboard.setOnClickListener(v -> {
            startActivity(new Intent(this, DashboardActivity.class));
            finish();
        });

        btnLearn.setOnClickListener(v -> {
            startActivity(new Intent(this, LearnActivity.class));
            finish();
        });

        btnProfile.setOnClickListener(v -> {
            startActivity(new Intent(this, ProfileActivity.class));
            finish();
        });

        btnRules.setOnClickListener(v -> {}); // already here

        ruleList = new ArrayList<>();
        ruleList.add(new Rule("Follow Traffic Signals", "Always stop at red lights"));
        ruleList.add(new Rule("No Littering", "Keep public places clean"));
        ruleList.add(new Rule("Wear Helmet", "Mandatory for two-wheelers"));
        ruleList.add(new Rule("Use Zebra Crossing", "Cross roads safely"));

        adapter = new RuleAdapter(this, ruleList, rule -> showFollowDialog(rule));

        recyclerRules.setLayoutManager(new LinearLayoutManager(this));
        recyclerRules.setAdapter(adapter);
    }

    private void showFollowDialog(Rule rule) {
        new AlertDialog.Builder(this)
                .setTitle(rule.title)
                .setMessage("Did you follow this rule today?")
                .setPositiveButton("Followed", (d, w) -> saveRuleStatus(rule.title, true))
                .setNegativeButton("Not Followed", (d, w) -> saveRuleStatus(rule.title, false))
                .show();
    }

    private void saveRuleStatus(String ruleTitle, boolean followed) {
        prefs.edit().putBoolean(ruleTitle, followed).apply();
        checkAndUpdateStreak();
        adapter.notifyDataSetChanged();
    }

    // ---------------- STREAK LOGIC ----------------

    private void checkAndUpdateStreak() {
        boolean anyFollowed = false;

        for (String rule : rules) {
            if (prefs.getBoolean(rule, false)) {
                anyFollowed = true;
                break;
            }
        }

        long today = getTodayDate();
        long lastLogDate = prefs.getLong("last_log_date", 0);
        int streak = prefs.getInt("streak", 0);

        if (!anyFollowed) {
            prefs.edit()
                    .putInt("streak", 1)
                    .putLong("last_log_date", today)
                    .apply();
            return;
        }

        if (lastLogDate == 0) {
            streak = 1;
        } else {
            long diff = today - lastLogDate;

            if (diff == 24 * 60 * 60 * 1000L) {
                streak++;
            } else if (diff > 24 * 60 * 60 * 1000L) {
                streak = 1;
            } else {
                return;
            }
        }

        prefs.edit()
                .putInt("streak", streak)
                .putLong("last_log_date", today)
                .apply();
    }

    private long getTodayDate() {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }
}
