package com.sanika.ruleup.ui.dashboard;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.sanika.ruleup.R;
import com.sanika.ruleup.data.RuleRepository;
import com.sanika.ruleup.ui.learn.LearnActivity;
import com.sanika.ruleup.ui.map.MapActivity;
import com.sanika.ruleup.ui.map.ReportItem;
import com.sanika.ruleup.ui.profile.ProfileActivity;
import com.sanika.ruleup.ui.rules.RulesActivity;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class DashboardActivity extends AppCompatActivity {

    LinearLayout btnRules, btnMap, btnLearn, btnProfile;
    TextView txtScore, txtTier, txtStreakBonus, txtCurrentStreak;
    TextView txtStrongHabit, txtWeakHabit, txtTodayFollowed, txtTodayNotFollowed, txtTodayMessage;
    TextView tvGreeting, tvGarbageCount, tvPotholeCount, tvTrafficCount, tvNoiseCount;
    TextView tvCommunityCount, tvMyReportsCount;
    RecyclerView rvRecentActivity;
    RecentReportAdapter recentReportAdapter;
    LinearProgressIndicator progressScore;
    View streakDot1, streakDot2, streakDot3, streakDot4, streakDot5, streakDot6, streakDot7;
    CardView cardStrong, cardWeak;
    private DatabaseReference reportsRef;
    private ValueEventListener reportsListener;
    private DatabaseReference userRef;
    private ValueEventListener userStreakListener;

    private static final String[] RULE_TITLES = {
            "Follow Traffic Signals",
            "No Littering",
            "Wear Helmet",
            "Use Zebra Crossing"
    };
    private static final int TOTAL_RULES = 4;

    private RuleRepository ruleRepository;
    private SharedPreferences prefs;
    private int latestFollowedCount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        btnRules = findViewById(R.id.btnRules);
        btnMap = findViewById(R.id.btnMap);
        btnLearn = findViewById(R.id.btnLearn);
        btnProfile = findViewById(R.id.btnProfile);

        txtScore = findViewById(R.id.txtScore);
        txtTier = findViewById(R.id.txtTier);
        txtStreakBonus = findViewById(R.id.txtStreakBonus);
        txtCurrentStreak = findViewById(R.id.txtCurrentStreak);
        txtStrongHabit = findViewById(R.id.txtStrongHabit);
        txtWeakHabit = findViewById(R.id.txtWeakHabit);
        txtTodayFollowed = findViewById(R.id.txtTodayFollowed);
        txtTodayNotFollowed = findViewById(R.id.txtTodayNotFollowed);
        txtTodayMessage = findViewById(R.id.txtTodayMessage);
        tvGreeting = findViewById(R.id.tvGreeting);
        tvGarbageCount = findViewById(R.id.tvGarbageCount);
        tvPotholeCount = findViewById(R.id.tvPotholeCount);
        tvTrafficCount = findViewById(R.id.tvTrafficCount);
        tvNoiseCount = findViewById(R.id.tvNoiseCount);
        tvCommunityCount = findViewById(R.id.tvCommunityCount);
        tvMyReportsCount = findViewById(R.id.tvMyReportsCount);
        rvRecentActivity = findViewById(R.id.rvRecentActivity);
        progressScore = findViewById(R.id.progressScore);
        cardStrong = findViewById(R.id.cardStrong);
        cardWeak = findViewById(R.id.cardWeak);

        streakDot1 = findViewById(R.id.streakDot1);
        streakDot2 = findViewById(R.id.streakDot2);
        streakDot3 = findViewById(R.id.streakDot3);
        streakDot4 = findViewById(R.id.streakDot4);
        streakDot5 = findViewById(R.id.streakDot5);
        streakDot6 = findViewById(R.id.streakDot6);
        streakDot7 = findViewById(R.id.streakDot7);

        ruleRepository = new RuleRepository(this);
        prefs = getSharedPreferences("RulePrefs", MODE_PRIVATE);
        reportsRef = FirebaseDatabase.getInstance().getReference("reports");
        recentReportAdapter = new RecentReportAdapter();
        rvRecentActivity.setLayoutManager(new LinearLayoutManager(this));
        rvRecentActivity.setAdapter(recentReportAdapter);

        btnRules.setOnClickListener(v ->
                startActivity(new Intent(this, RulesActivity.class)));

        btnLearn.setOnClickListener(v ->
                startActivity(new Intent(this, LearnActivity.class)));

        btnMap.setOnClickListener(v ->
                startActivity(new Intent(this, MapActivity.class)));

        btnProfile.setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));

        cardStrong.setOnClickListener(v ->
                startActivity(new Intent(this, RulesActivity.class)));

        cardWeak.setOnClickListener(v ->
                startActivity(new Intent(this, RulesActivity.class)));

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null && user.getDisplayName() != null && !user.getDisplayName().trim().isEmpty()) {
            tvGreeting.setText("Hello, " + user.getDisplayName());
        } else {
            tvGreeting.setText("Hello, User");
        }

        observeReports();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDashboardData();
    }

    private void loadDashboardData() {
        ruleRepository.loadRules(new RuleRepository.RuleLoadCallback() {
            @Override
            public void onLoaded(Map<String, Boolean> ruleStatusMap) {
                runOnUiThread(() -> applyRulesToUi(ruleStatusMap));
            }
        });

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            int localStreak = prefs.getInt("streak", 0);
            applyStreakToUi(localStreak);
            detachUserStreakListener();
            return;
        }

        attachUserStreakListener(user.getUid());
    }

    private void attachUserStreakListener(String uid) {
        DatabaseReference nextUserRef = FirebaseDatabase.getInstance().getReference()
                .child("users")
                .child(uid);
        if (userRef != null && userStreakListener != null && userRef != nextUserRef) {
            userRef.removeEventListener(userStreakListener);
            userStreakListener = null;
        }
        userRef = nextUserRef;

        if (userStreakListener != null) return;

        userStreakListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                int fallback = prefs.getInt("streak", 0);
                int streak = readStreak(snapshot, fallback);
                prefs.edit().putInt("streak", streak).apply();
                applyStreakToUi(streak);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                int localStreak = prefs.getInt("streak", 0);
                applyStreakToUi(localStreak);
            }
        };
        userRef.addValueEventListener(userStreakListener);
    }

    private int readStreak(DataSnapshot snapshot, int fallback) {
        Long streakCountLong = snapshot.child("streakCount").getValue(Long.class);
        if (streakCountLong != null) return Math.max(0, streakCountLong.intValue());

        Integer streakCountInt = snapshot.child("streakCount").getValue(Integer.class);
        if (streakCountInt != null) return Math.max(0, streakCountInt);

        Long streakLong = snapshot.child("streak").getValue(Long.class);
        if (streakLong != null) return Math.max(0, streakLong.intValue());

        Integer streakInt = snapshot.child("streak").getValue(Integer.class);
        if (streakInt != null) return Math.max(0, streakInt);

        return Math.max(0, fallback);
    }

    private void detachUserStreakListener() {
        if (userRef != null && userStreakListener != null) {
            userRef.removeEventListener(userStreakListener);
            userStreakListener = null;
        }
    }

    private void applyRulesToUi(Map<String, Boolean> ruleStatusMap) {
        int followedCount = 0;
        String strongest = "No data yet";
        String weakest = "No data yet";

        for (String rule : RULE_TITLES) {
            boolean followed = ruleStatusMap != null && Boolean.TRUE.equals(ruleStatusMap.get(rule));
            if (followed) {
                followedCount++;
                strongest = rule;
            } else {
                weakest = rule;
            }
        }

        int score = (followedCount * 100) / TOTAL_RULES;
        int notFollowed = TOTAL_RULES - followedCount;
        String tier = getTierForScore(score);
        latestFollowedCount = followedCount;

        txtScore.setText(score + " / 100");
        progressScore.setProgress(score);
        txtTodayFollowed.setText("Followed today: " + followedCount);
        txtTodayNotFollowed.setText("Not followed today: " + notFollowed);
        txtStrongHabit.setText(strongest);
        txtWeakHabit.setText(weakest);
        txtTodayMessage.setText(buildTodayMessage(score, followedCount, TOTAL_RULES));

        txtTier.setText(tier);
        int tierColor;
        if ("Gold".equals(tier)) {
            tierColor = Color.parseColor("#F59E0B");
        } else if ("Silver".equals(tier)) {
            tierColor = Color.parseColor("#6B7280");
        } else {
            tierColor = Color.parseColor("#92400E");
        }
        txtTier.setBackgroundTintList(ColorStateList.valueOf(tierColor));
    }

    private void applyStreakToUi(int streak) {
        if (streak <= 0 && latestFollowedCount > 0) {
            // Fallback so today's streak is visible until cloud sync completes.
            streak = 1;
        }
        updateStreakHistory(streak);
        int streakBonus = calculateStreakBonus(streak);
        txtStreakBonus.setText("Streak bonus: +" + streakBonus);
        txtCurrentStreak.setText(streak + " day streak");
    }

    private String getTierForScore(int score) {
        if (score >= 76) return "Gold";
        if (score >= 41) return "Silver";
        return "Bronze";
    }

    private String buildTodayMessage(int score, int followedCount, int totalRules) {
        if (totalRules <= 0) return "Start by adding your first rule.";
        float completion = (float) followedCount / (float) totalRules;

        if (completion >= 1.0f && score >= 90) {
            return "Perfect day! You followed all your civic rules.";
        } else if (completion >= 0.6f) {
            return "Nice work - you are building strong civic habits.";
        } else if (completion > 0f) {
            return "Good start. Try following one more rule today.";
        } else {
            return "Every small action counts - pick one habit to start today.";
        }
    }

    private int calculateStreakBonus(int streak) {
        if (streak >= 10) return 40;
        if (streak >= 6) return 35;
        if (streak >= 3) return 25;
        if (streak >= 1) return 10;
        return 0;
    }

    private void updateStreakHistory(int streak) {
        View[] dots = {
                streakDot1, streakDot2, streakDot3, streakDot4,
                streakDot5, streakDot6, streakDot7
        };

        // Reset all dots first
        for (View dot : dots) {
            setStreakDot(dot, false);
        }

        if (streak <= 0) return;

        int activeDays = Math.min(streak, 7);
        int todayIndex = getTodayMonBasedIndex();

        // Mark last N days ending today (Mon-Sun row)
        for (int i = 0; i < activeDays; i++) {
            int index = todayIndex - i;
            if (index < 0) {
                index += 7;
            }
            setStreakDot(dots[index], true);
        }
    }

    private int getTodayMonBasedIndex() {
        int day = Calendar.getInstance().get(Calendar.DAY_OF_WEEK);
        switch (day) {
            case Calendar.MONDAY:
                return 0;
            case Calendar.TUESDAY:
                return 1;
            case Calendar.WEDNESDAY:
                return 2;
            case Calendar.THURSDAY:
                return 3;
            case Calendar.FRIDAY:
                return 4;
            case Calendar.SATURDAY:
                return 5;
            case Calendar.SUNDAY:
            default:
                return 6;
        }
    }

    private void setStreakDot(View view, boolean active) {
        if (view == null) return;

        int color = active
                ? Color.parseColor("#10B981")
                : Color.parseColor("#E5E7EB");

        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setColor(color);

        view.setBackground(drawable);
    }

    private void observeReports() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            tvGarbageCount.setText("0");
            tvPotholeCount.setText("0");
            tvTrafficCount.setText("0");
            tvNoiseCount.setText("0");
            tvCommunityCount.setText("0");
            tvMyReportsCount.setText("0");
            recentReportAdapter.submitList(new ArrayList<>());
            return;
        }
        String uid = user.getUid();

        if (reportsListener != null) {
            reportsRef.removeEventListener(reportsListener);
        }

        reportsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                int garbage = 0;
                int pothole = 0;
                int traffic = 0;
                int noise = 0;
                int communityCount = 0;
                int myCount = 0;
                List<ReportItem> myReports = new ArrayList<>();

                for (DataSnapshot child : snapshot.getChildren()) {
                    String reportUserId = child.child("userId").getValue(String.class);
                    String type = child.child("type").getValue(String.class);
                    Double latitude = child.child("latitude").getValue(Double.class);
                    Double longitude = child.child("longitude").getValue(Double.class);
                    String description = child.child("description").getValue(String.class);
                    String imageUrl = child.child("imageUrl").getValue(String.class);
                    Long timestamp = child.child("timestamp").getValue(Long.class);
                    String address = child.child("address").getValue(String.class);
                    String status = child.child("status").getValue(String.class);

                    communityCount++;
                    if (reportUserId == null || !reportUserId.equals(uid)) {
                        continue;
                    }

                    myCount++;
                    if ("Garbage".equals(type)) garbage++;
                    if ("Pothole".equals(type)) pothole++;
                    if ("Traffic".equals(type)) traffic++;
                    if ("Noise".equals(type)) noise++;

                    myReports.add(new ReportItem(
                            reportUserId,
                            type != null ? type : "",
                            latitude != null ? latitude : 0.0,
                            longitude != null ? longitude : 0.0,
                            description != null ? description : "",
                            imageUrl != null ? imageUrl : "",
                            timestamp != null ? timestamp : 0L,
                            address != null ? address : "",
                            status != null ? status : "open"
                    ));
                }

                Collections.sort(myReports, (a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));
                if (myReports.size() > 5) {
                    myReports = new ArrayList<>(myReports.subList(0, 5));
                }

                tvGarbageCount.setText(String.valueOf(garbage));
                tvPotholeCount.setText(String.valueOf(pothole));
                tvTrafficCount.setText(String.valueOf(traffic));
                tvNoiseCount.setText(String.valueOf(noise));
                tvCommunityCount.setText(String.valueOf(communityCount));
                tvMyReportsCount.setText(String.valueOf(myCount));
                recentReportAdapter.submitList(myReports);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        };

        reportsRef.addValueEventListener(reportsListener);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (reportsRef != null && reportsListener != null) {
            reportsRef.removeEventListener(reportsListener);
        }
        detachUserStreakListener();
    }
}