package com.sanika.ruleup.ui.profile;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.sanika.ruleup.R;
import com.sanika.ruleup.ui.dashboard.DashboardActivity;
import com.sanika.ruleup.ui.learn.LearnActivity;
import com.sanika.ruleup.ui.rules.RulesActivity;

import nl.dionsegijn.konfetti.xml.KonfettiView;
import nl.dionsegijn.konfetti.core.Party;
import nl.dionsegijn.konfetti.core.PartyFactory;
import nl.dionsegijn.konfetti.core.emitter.Emitter;
import nl.dionsegijn.konfetti.core.emitter.EmitterConfig;
import nl.dionsegijn.konfetti.core.models.Shape;

import java.util.concurrent.TimeUnit;

public class ProfileActivity extends AppCompatActivity {

    LinearLayout btnDashboard, btnRules, btnLearn;
    TextView txtScore, txtRulesCount, txtStreak;
    SharedPreferences prefs;
    KonfettiView konfettiView;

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
        btnRules = findViewById(R.id.btnRules);
        btnLearn = findViewById(R.id.btnLearn);

        txtScore = findViewById(R.id.txtScore);
        txtRulesCount = findViewById(R.id.txtRulesCount);
        txtStreak = findViewById(R.id.txtStreak);
        konfettiView = findViewById(R.id.konfettiView);

        prefs = getSharedPreferences("RulePrefs", MODE_PRIVATE);

        btnDashboard.setOnClickListener(v ->
                startActivity(new Intent(this, DashboardActivity.class)));

        btnRules.setOnClickListener(v ->
                startActivity(new Intent(this, RulesActivity.class)));

        btnLearn.setOnClickListener(v ->
                startActivity(new Intent(this, LearnActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateStats();
    }

    private void updateStats() {
        int followedCount = 0;

        for (String rule : rules) {
            if (prefs.getBoolean(rule, false)) {
                followedCount++;
            }
        }

        int score = (followedCount * 100) / rules.length;
        int streak = prefs.getInt("streak", 1);
        lastStreak = prefs.getInt("last_streak", 1);

        txtScore.setText(String.valueOf(score));
        txtRulesCount.setText(String.valueOf(followedCount));
        txtStreak.setText(String.valueOf(streak));

        if (streak > lastStreak) {
            showConfetti();
        }

        prefs.edit().putInt("last_streak", streak).apply();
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
