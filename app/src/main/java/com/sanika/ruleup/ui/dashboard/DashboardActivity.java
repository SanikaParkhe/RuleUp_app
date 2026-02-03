package com.sanika.ruleup.ui.dashboard;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.sanika.ruleup.R;
import com.sanika.ruleup.ui.learn.LearnActivity;
import com.sanika.ruleup.ui.profile.ProfileActivity;
import com.sanika.ruleup.ui.rules.RulesActivity;

public class DashboardActivity extends AppCompatActivity {

    LinearLayout btnRules, btnLearn, btnProfile;
    TextView txtScore, txtStrongHabit, txtWeakHabit;
    CardView cardStrong, cardWeak;
    SharedPreferences prefs;

    String[] rules = {
            "Follow Traffic Signals",
            "No Littering",
            "Wear Helmet",
            "Use Zebra Crossing"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        btnRules = findViewById(R.id.btnRules);
        btnLearn = findViewById(R.id.btnLearn);
        btnProfile = findViewById(R.id.btnProfile);

        txtScore = findViewById(R.id.txtScore);
        txtStrongHabit = findViewById(R.id.txtStrongHabit);
        txtWeakHabit = findViewById(R.id.txtWeakHabit);

        cardStrong = findViewById(R.id.cardStrong);
        cardWeak = findViewById(R.id.cardWeak);

        prefs = getSharedPreferences("RulePrefs", MODE_PRIVATE);

        btnRules.setOnClickListener(v ->
                startActivity(new Intent(this, RulesActivity.class)));

        btnLearn.setOnClickListener(v ->
                startActivity(new Intent(this, LearnActivity.class)));

        btnProfile.setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));

        cardStrong.setOnClickListener(v ->
                startActivity(new Intent(this, RulesActivity.class)));

        cardWeak.setOnClickListener(v ->
                startActivity(new Intent(this, RulesActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateDashboard();
    }

    private void updateDashboard() {
        int followedCount = 0;
        String strongest = "No data yet";
        String weakest = "No data yet";

        for (String rule : rules) {
            boolean followed = prefs.getBoolean(rule, false);

            if (followed) {
                followedCount++;
                strongest = rule;
            } else {
                weakest = rule;
            }
        }

        int score = (followedCount * 100) / rules.length;

        txtScore.setText(score + " / 100");
        txtStrongHabit.setText(strongest);
        txtWeakHabit.setText(weakest);
    }
}
