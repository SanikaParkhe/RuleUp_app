package com.sanika.ruleup.ui.learn;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.sanika.ruleup.R;
import com.sanika.ruleup.model.FlashCard;
import com.sanika.ruleup.ui.dashboard.DashboardActivity;
import com.sanika.ruleup.ui.map.MapActivity;
import com.sanika.ruleup.ui.profile.ProfileActivity;
import com.sanika.ruleup.ui.rules.RulesActivity;

import java.util.ArrayList;
import java.util.List;

public class LearnActivity extends AppCompatActivity {

    LinearLayout btnDashboard,btnMap, btnRules, btnProfile;
    ImageView imgFlash;
    TextView txtFlash;
    LinearLayout cardContainer;

    List<FlashCard> cards = new ArrayList<>();
    int currentIndex = 0;
    GestureDetector gestureDetector;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_learn);

        btnDashboard = findViewById(R.id.btnDashboard);
        btnMap = findViewById(R.id.btnMap);
        btnRules = findViewById(R.id.btnRules);
        btnProfile = findViewById(R.id.btnProfile);

        imgFlash = findViewById(R.id.imgFlash);
        txtFlash = findViewById(R.id.txtFlash);
        cardContainer = findViewById(R.id.cardContainer);

        btnDashboard.setOnClickListener(v ->
                startActivity(new Intent(this, DashboardActivity.class)));

        btnRules.setOnClickListener(v ->
                startActivity(new Intent(this, RulesActivity.class)));

        btnMap.setOnClickListener(v ->
                startActivity(new Intent(this, MapActivity.class)));

        btnProfile.setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));

        loadCards();
        showCard();

        gestureDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {

            private static final int SWIPE_THRESHOLD = 50;
            private static final int SWIPE_VELOCITY_THRESHOLD = 50;

            @Override
            public boolean onDown(MotionEvent e) {
                return true; // IMPORTANT
            }

            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2,
                                   float velocityX, float velocityY) {

                float diffX = e2.getX() - e1.getX();

                if (Math.abs(diffX) > Math.abs(e2.getY() - e1.getY())) {
                    if (Math.abs(diffX) > SWIPE_THRESHOLD &&
                            Math.abs(velocityX) > SWIPE_VELOCITY_THRESHOLD) {

                        if (diffX > 0) {
                            onSwipeRight();
                        } else {
                            onSwipeLeft();
                        }
                        return true;
                    }
                }
                return false;
            }
        });

        cardContainer.setOnTouchListener((v, event) -> {
            gestureDetector.onTouchEvent(event);
            return true; // IMPORTANT
        });
    }

    private void loadCards() {
        cards.add(new FlashCard(R.drawable.img1,
                "Throwing garbage on the road is okay?", false));
        cards.add(new FlashCard(R.drawable.img2,
                "Stopping at red light is correct behavior", true));
        cards.add(new FlashCard(R.drawable.img3,
                "Crossing road anywhere is safe", false));
        cards.add(new FlashCard(R.drawable.img4,
                "Wearing helmet while riding is mandatory", true));
        cards.add(new FlashCard(R.drawable.img5,
                "Using mobile while driving is safe", false));
        cards.add(new FlashCard(R.drawable.img6,
                "Walking on footpath is correct civic behavior", true));
        cards.add(new FlashCard(R.drawable.img7,
                "Spitting in public places is acceptable", false));
        cards.add(new FlashCard(R.drawable.img8,
                "Using zebra crossing helps prevent accidents", true));
    }

    private void showCard() {
        if (currentIndex >= cards.size()) currentIndex = 0;

        FlashCard card = cards.get(currentIndex);
        imgFlash.setImageResource(card.imageRes);
        txtFlash.setText(card.text);
        cardContainer.setBackgroundColor(Color.WHITE);
    }

    private void onSwipeRight() {
        checkAnswer(true);
    }

    private void onSwipeLeft() {
        checkAnswer(false);
    }

    private void checkAnswer(boolean userSaysCorrect) {
        FlashCard card = cards.get(currentIndex);

        // Semi-transparent overlays
        int greenOverlay = Color.parseColor("#8034D399"); // soft green (50% alpha)
        int redOverlay   = Color.parseColor("#80EF4444"); // soft red (50% alpha)

        if (card.isCorrect == userSaysCorrect) {
            cardContainer.setBackgroundColor(greenOverlay);
        } else {
            cardContainer.setBackgroundColor(redOverlay);
        }

        cardContainer.postDelayed(() -> {
            currentIndex++;
            showCard(); // resets to white
        }, 600);
    }

}
