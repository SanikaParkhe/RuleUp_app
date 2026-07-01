package com.sanika.ruleup.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Map;

/**
 * Repository for rule follow status. Uses Firebase Realtime Database as primary storage;
 * SharedPreferences is used as fallback when user is not logged in or when Firebase is unavailable.
 */
public class RuleRepository {

    private static final String PREFS_NAME = "RulePrefs";
    private static final String PATH_USERS = "users";
    private static final String PATH_RULES = "rules";

    private final FirebaseAuth auth;
    private final DatabaseReference dbRef;
    private final SharedPreferences prefs;

    public RuleRepository(Context context) {
        this.auth = FirebaseAuth.getInstance();
        DatabaseReference ref = null;
        try {
            if (FirebaseApp.getInstance() != null) {
                ref = FirebaseDatabase.getInstance().getReference();
            }
        } catch (Exception ignored) {
        }
        this.dbRef = ref;
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Saves rule status to Firebase (if user is logged in) and always to SharedPreferences as fallback/sync.
     */
    public void saveRuleStatus(String ruleTitle, boolean followed) {
        // Always persist to SharedPreferences so Dashboard, Profile, and streak logic stay in sync
        prefs.edit().putBoolean(ruleTitle, followed).apply();

        if (auth.getCurrentUser() == null || dbRef == null) {
            return;
        }

        String uid = auth.getCurrentUser().getUid();
        DatabaseReference userRulesRef = dbRef.child(PATH_USERS).child(uid).child(PATH_RULES);
        userRulesRef.child(ruleTitle).setValue(followed);
    }

    /**
     * Loads rule statuses from Firebase (if user is logged in); on success merges into SharedPreferences and invokes callback.
     * On no user or error, loads from SharedPreferences and invokes callback (fallback).
     */
    public void loadRules(RuleLoadCallback callback) {
        if (auth.getCurrentUser() == null || dbRef == null) {
            loadFromPrefsAndNotify(callback);
            return;
        }

        String uid = auth.getCurrentUser().getUid();
        DatabaseReference userRulesRef = dbRef.child(PATH_USERS).child(uid).child(PATH_RULES);

        userRulesRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Map<String, Boolean> map = new HashMap<>();
                if (snapshot.exists()) {
                    for (DataSnapshot child : snapshot.getChildren()) {
                        String key = child.getKey();
                        Boolean value = child.getValue(Boolean.class);
                        if (key != null && value != null) {
                            map.put(key, value);
                        }
                    }
                }
                // Sync loaded Firebase data into SharedPreferences so UI and RuleManager see it
                SharedPreferences.Editor editor = prefs.edit();
                for (Map.Entry<String, Boolean> e : map.entrySet()) {
                    editor.putBoolean(e.getKey(), e.getValue());
                }
                editor.apply();
                callback.onLoaded(map);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                loadFromPrefsAndNotify(callback);
            }
        });
    }

    private void loadFromPrefsAndNotify(RuleLoadCallback callback) {
        Map<String, Boolean> map = new HashMap<>();
        for (Map.Entry<String, ?> e : prefs.getAll().entrySet()) {
            if (e.getValue() instanceof Boolean) {
                map.put(e.getKey(), (Boolean) e.getValue());
            }
        }
        callback.onLoaded(map);
    }

    public interface RuleLoadCallback {
        void onLoaded(Map<String, Boolean> ruleStatusMap);
    }
}
