package com.sanika.ruleup.ui.rules;

import android.content.Intent;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import android.os.Bundle;
import android.widget.LinearLayout;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.sanika.ruleup.R;
import com.sanika.ruleup.data.RuleRepository;
import com.sanika.ruleup.model.Rule;
import com.sanika.ruleup.ui.dashboard.DashboardActivity;
import com.sanika.ruleup.ui.learn.LearnActivity;
import com.sanika.ruleup.ui.profile.ProfileActivity;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Map;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class RulesActivity extends AppCompatActivity {

    RecyclerView recyclerRules;
    List<Rule> ruleList;
    RuleAdapter adapter;
    RuleRepository ruleRepository;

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
        ruleRepository = new RuleRepository(this);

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

        loadRulesAndRefreshUi();
    }

    private void loadRulesAndRefreshUi() {
        ruleRepository.loadRules(new RuleRepository.RuleLoadCallback() {
            @Override
            public void onLoaded(Map<String, Boolean> ruleStatusMap) {
                runOnUiThread(() -> {
                    if (!isFinishing() && adapter != null) {
                        adapter.notifyDataSetChanged();
                    }
                });
            }
        });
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
        ruleRepository.saveRuleStatus(ruleTitle, followed);
        checkAndUpdateStreak();
        adapter.notifyDataSetChanged();
    }

    // ---------------- STREAK LOGIC ----------------

    private void checkAndUpdateStreak() {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            return;
        }

        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        DatabaseReference userRef = FirebaseDatabase.getInstance()
                .getReference()
                .child("users")
                .child(uid);

        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                Integer streakCount = snapshot.child("streakCount").getValue(Integer.class);
                String lastActiveDate = snapshot.child("lastActiveDate").getValue(String.class);
                String today = getTodayDate();

                int updatedStreak;
                if (lastActiveDate == null || streakCount == null) {
                    updatedStreak = 1;
                } else if (today.equals(lastActiveDate)) {
                    updatedStreak = streakCount; // already counted today
                } else if (isYesterday(lastActiveDate, today)) {
                    updatedStreak = streakCount + 1;
                } else {
                    updatedStreak = 1;
                }

                if (lastActiveDate == null || !today.equals(lastActiveDate) || streakCount == null) {
                    userRef.child("streakCount").setValue(updatedStreak);
                    userRef.child("lastActiveDate").setValue(today);
                }
            }

            @Override
            public void onCancelled(DatabaseError error) { }
        });
    }

    private String getTodayDate() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        return sdf.format(new Date());
    }

    private boolean isYesterday(String lastDate, String today) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        try {
            Date last = sdf.parse(lastDate);
            Date todayDate = sdf.parse(today);
            if (last == null || todayDate == null) return false;

            Calendar cal = Calendar.getInstance();
            cal.setTime(todayDate);
            cal.add(Calendar.DAY_OF_YEAR, -1);
            String yesterday = sdf.format(cal.getTime());
            return yesterday.equals(lastDate);
        } catch (Exception e) {
            return false;
        }
    }
}
