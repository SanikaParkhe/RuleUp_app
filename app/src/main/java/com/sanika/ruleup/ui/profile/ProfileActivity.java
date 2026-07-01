package com.sanika.ruleup.ui.profile;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.sanika.ruleup.R;
import com.sanika.ruleup.data.RuleRepository;
import com.sanika.ruleup.ui.dashboard.DashboardActivity;
import com.sanika.ruleup.ui.learn.LearnActivity;
import com.sanika.ruleup.ui.map.MapActivity;
import com.sanika.ruleup.ui.rules.RulesActivity;

import nl.dionsegijn.konfetti.xml.KonfettiView;
import nl.dionsegijn.konfetti.core.Party;
import nl.dionsegijn.konfetti.core.PartyFactory;
import nl.dionsegijn.konfetti.core.emitter.Emitter;
import nl.dionsegijn.konfetti.core.emitter.EmitterConfig;
import nl.dionsegijn.konfetti.core.models.Shape;

import java.util.concurrent.TimeUnit;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.Map;

public class ProfileActivity extends AppCompatActivity {

    LinearLayout btnDashboard, btnMap, btnRules, btnLearn;
    TextView txtScore, txtRulesCount, txtStreak;
    SharedPreferences prefs;
    KonfettiView konfettiView;
    RuleRepository ruleRepository;

    String[] rules = {
            "Follow Traffic Signals",
            "No Littering",
            "Wear Helmet",
            "Use Zebra Crossing"
    };

    int lastStreak;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        btnDashboard = findViewById(R.id.btnDashboard);
        btnMap = findViewById(R.id.btnMap);
        btnRules = findViewById(R.id.btnRules);
        btnLearn = findViewById(R.id.btnLearn);

        txtScore = findViewById(R.id.txtScore);
        txtRulesCount = findViewById(R.id.txtRulesCount);
        txtStreak = findViewById(R.id.txtStreak);
        konfettiView = findViewById(R.id.konfettiView);

        prefs = getSharedPreferences("RulePrefs", MODE_PRIVATE);
        ruleRepository = new RuleRepository(this);

        btnDashboard.setOnClickListener(v ->
                startActivity(new Intent(this, DashboardActivity.class)));

        btnRules.setOnClickListener(v ->
                startActivity(new Intent(this, RulesActivity.class)));

        btnMap.setOnClickListener(v ->
                startActivity(new Intent(this, MapActivity.class)));

        btnLearn.setOnClickListener(v ->
                startActivity(new Intent(this, LearnActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        syncStreakWithFirebase();
        loadRuleStats();
    }

    private void syncStreakWithFirebase() {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            updateStreakUi(prefs.getInt("streak", 1));
            return;
        }

        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        DatabaseReference userRef = FirebaseDatabase.getInstance().getReference()
                .child("users")
                .child(uid);

        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Integer cloudStreak = snapshot.child("streakCount").getValue(Integer.class);
                String lastActiveDate = snapshot.child("lastActiveDate").getValue(String.class);

                String today = getTodayDate();
                int newStreak;

                if (lastActiveDate == null || cloudStreak == null) {
                    newStreak = 1;
                } else if (today.equals(lastActiveDate)) {
                    newStreak = cloudStreak;
                } else if (isYesterday(lastActiveDate, today)) {
                    newStreak = cloudStreak + 1;
                } else {
                    newStreak = 1;
                }

                if (lastActiveDate == null || !today.equals(lastActiveDate) || cloudStreak == null) {
                    userRef.child("streakCount").setValue(newStreak);
                    userRef.child("lastActiveDate").setValue(today);
                }

                prefs.edit().putInt("streak", newStreak).apply();
                updateStreakUi(newStreak);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                updateStreakUi(prefs.getInt("streak", 1));
            }
        });
    }

    private void loadRuleStats() {
        ruleRepository.loadRules(new RuleRepository.RuleLoadCallback() {
            @Override
            public void onLoaded(Map<String, Boolean> ruleStatusMap) {
                runOnUiThread(() -> updateRuleStatsUi(ruleStatusMap));
            }
        });
    }

    private void updateRuleStatsUi(Map<String, Boolean> ruleStatusMap) {
        int followedCount = 0;

        for (String rule : rules) {
            if (Boolean.TRUE.equals(ruleStatusMap.get(rule))) {
                followedCount++;
            }
        }

        int score = (followedCount * 100) / rules.length;
        txtScore.setText(String.valueOf(score));
        txtRulesCount.setText(String.valueOf(followedCount));
    }

    private void updateStreakUi(int streak) {
        lastStreak = prefs.getInt("last_streak", 1);

        txtStreak.setText(String.valueOf(streak));

        if (streak > lastStreak) {
            showConfetti();
        }

        prefs.edit().putInt("last_streak", streak).apply();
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
        } catch (ParseException e) {
            return false;
        }
    }

    private void showConfetti() {
        EmitterConfig emitterConfig = new Emitter(2, TimeUnit.SECONDS)
                .perSecond(100);

        Party party = new PartyFactory(emitterConfig)
                .spread(360)
                .shapes(Shape.Circle.INSTANCE, Shape.Square.INSTANCE)
                .colors(java.util.Arrays.asList(
                        Color.parseColor("#0D9488"),
                        Color.YELLOW,
                        Color.MAGENTA
                ))
                .setSpeedBetween(6f, 12f)
                .position(0.5f, 0.0f)
                .build();

        konfettiView.start(party);
    }

}
