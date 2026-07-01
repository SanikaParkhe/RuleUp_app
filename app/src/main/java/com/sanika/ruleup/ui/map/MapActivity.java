package com.sanika.ruleup.ui.map;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.sanika.ruleup.R;
import com.sanika.ruleup.ui.auth.LoginActivity;
import com.sanika.ruleup.ui.dashboard.DashboardActivity;
import com.sanika.ruleup.ui.learn.LearnActivity;
import com.sanika.ruleup.ui.profile.ProfileActivity;
import com.sanika.ruleup.ui.rules.RulesActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MapActivity extends AppCompatActivity implements OnMapReadyCallback  {

    private static final String[] ISSUE_TYPES = {"Garbage", "Pothole", "Traffic", "Noise"};
    private static final int LOCATION_REQUEST_CODE = 101;

    // ── Map & Location ────────────────────────────────────────────────────────
    private GoogleMap mMap;
    private FusedLocationProviderClient fusedClient;
    private LatLng currentUserLatLng;
    private boolean isMapReady = false;

    // Live location updates — keeps currentUserLatLng fresh on real devices
    private final LocationCallback liveLocationCallback = new LocationCallback() {
        @Override
        public void onLocationResult(@NonNull LocationResult result) {
            if (result.getLastLocation() != null) {
                currentUserLatLng = new LatLng(
                        result.getLastLocation().getLatitude(),
                        result.getLastLocation().getLongitude());
            }
        }
    };

    // ── Firebase ──────────────────────────────────────────────────────────────
    private DatabaseReference reportsRef;
    private ValueEventListener reportsListener;
    private final List<ReportItem> issueList = new ArrayList<>();
    private String currentFilter = null;

    // ── Image pick (modern API — fixes deprecated startActivityForResult) ─────
    private Uri selectedImageUri = null;
    private ImageView dialogImagePreview; // reference kept so launcher callback can update it

    private final ActivityResultLauncher<Intent> imagePickLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == Activity.RESULT_OK
                                && result.getData() != null) {
                            selectedImageUri = result.getData().getData();
                            if (selectedImageUri != null && dialogImagePreview != null) {
                                dialogImagePreview.setImageURI(selectedImageUri);
                                dialogImagePreview.setVisibility(View.VISIBLE);
                            }
                        }
                    });

    // ── Background executor (geocoding off main thread) ───────────────────────
    private final ExecutorService bgExecutor = Executors.newSingleThreadExecutor();

    // ── UI ────────────────────────────────────────────────────────────────────
    LinearLayout btnDashboard, btnRules, btnLearn, btnMap, btnProfile;
    Button btnGarbage, btnPothole, btnTraffic, btnNoise, btnAll;
    View btnReport;

    // ─────────────────────────────────────────────────────────────────────────
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_map);

        fusedClient = LocationServices.getFusedLocationProviderClient(this);
        reportsRef  = FirebaseDatabase.getInstance().getReference("reports");

        // Bottom nav
        btnDashboard = findViewById(R.id.btnDashboard);
        btnRules     = findViewById(R.id.btnRules);
        btnLearn     = findViewById(R.id.btnLearn);
        btnMap       = findViewById(R.id.btnMap);
        btnProfile   = findViewById(R.id.btnProfile);

        btnDashboard.setOnClickListener(v -> startActivity(new Intent(this, DashboardActivity.class)));
        btnRules    .setOnClickListener(v -> startActivity(new Intent(this, RulesActivity.class)));
        btnLearn    .setOnClickListener(v -> startActivity(new Intent(this, LearnActivity.class)));
        btnProfile  .setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));

        // Filter buttons
        btnGarbage = findViewById(R.id.btnGarbage);
        btnPothole = findViewById(R.id.btnPothole);
        btnTraffic = findViewById(R.id.btnTraffic);
        btnNoise   = findViewById(R.id.btnNoise);
        btnAll     = findViewById(R.id.btnAll);

        btnGarbage.setOnClickListener(v -> applyFilter("Garbage"));
        btnPothole.setOnClickListener(v -> applyFilter("Pothole"));
        btnTraffic.setOnClickListener(v -> applyFilter("Traffic"));
        btnNoise  .setOnClickListener(v -> applyFilter("Noise"));
        btnAll    .setOnClickListener(v -> applyFilter(null));

        // Report FAB — disabled until map is ready, auth-gated
        btnReport = findViewById(R.id.btnReport);
        btnReport.setEnabled(false);
        btnReport.setOnClickListener(v -> {
            if (!isMapReady) {
                Toast.makeText(this, "Map is not ready yet", Toast.LENGTH_SHORT).show();
                return;
            }
            // FIX: auth check was missing in original — crashes silently on real device
            if (FirebaseAuth.getInstance().getCurrentUser() == null) {
                promptLogin();
                return;
            }
            openReportDialogAtCurrentLocation();
        });

        SupportMapFragment mapFragment = (SupportMapFragment)
                getSupportFragmentManager().findFragmentById(R.id.mapFragment);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    // ── OnMapReadyCallback ────────────────────────────────────────────────────
    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        isMapReady = true;
        btnReport.setEnabled(true); // enable FAB only now

        enableMyLocation();
        moveToCurrentLocationOrFallback();
        startLiveLocationUpdates(); // FIX: keeps currentUserLatLng fresh on real hardware

        // Auth-gate long-press too
        mMap.setOnMapLongClickListener(latLng -> {
            if (FirebaseAuth.getInstance().getCurrentUser() == null) {
                promptLogin();
                return;
            }
            showReportDialog(latLng);
        });

        observeReports();
    }

    // ── Location helpers ──────────────────────────────────────────────────────
    private void enableMyLocation() {
        if (mMap == null) return;
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            mMap.setMyLocationEnabled(true);
        } else {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_REQUEST_CODE);
        }
    }

    private void moveToCurrentLocationOrFallback() {
        LatLng pune = new LatLng(18.5204, 73.8567);
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(pune, 13f));
            return;
        }
        fusedClient.getLastLocation()
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        currentUserLatLng = new LatLng(location.getLatitude(), location.getLongitude());
                        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(currentUserLatLng, 15f));
                    } else {
                        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(pune, 13f));
                    }
                })
                .addOnFailureListener(e ->
                        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(pune, 13f)));
    }

    private void startLiveLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) return;

        LocationRequest request = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000L)
                .setMinUpdateIntervalMillis(2000L)
                .build();
        fusedClient.requestLocationUpdates(request, liveLocationCallback, getMainLooper());
    }

    /**
     * Called when user taps the FAB.
     * On real devices (Samsung A13 etc.) GPS may be cold — we handle all 3 cases:
     * 1. Already have location from live updates → use it immediately
     * 2. getLastLocation() returns a fix → use it
     * 3. No fix available → requestSingleFreshLocation() with named callback (KEY FIX)
     */
    private void openReportDialogAtCurrentLocation() {
        if (mMap == null) {
            Toast.makeText(this, "Map not ready", Toast.LENGTH_SHORT).show();
            return;
        }
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_REQUEST_CODE);
            Toast.makeText(this, "Allow location permission to report an issue", Toast.LENGTH_SHORT).show();
            return;
        }

        // Case 1: live updates already gave us a fix
        if (currentUserLatLng != null) {
            mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(currentUserLatLng, 16f));
            showReportDialog(currentUserLatLng);
            return;
        }

        // Case 2: try getLastLocation first (fast, works on warm GPS)
        fusedClient.getLastLocation()
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        currentUserLatLng = new LatLng(location.getLatitude(), location.getLongitude());
                        mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(currentUserLatLng, 16f));
                        showReportDialog(currentUserLatLng);
                    } else {
                        // Case 3: cold GPS on real device — request a fresh fix
                        requestSingleFreshLocation();
                    }
                })
                .addOnFailureListener(e -> requestSingleFreshLocation());
    }

    /**
     * KEY FIX for Samsung A13:
     * Uses a NAMED local variable for LocationCallback so removeLocationUpdates(this)
     * works correctly. Anonymous inline callbacks caused silent failures on real hardware.
     */
    private void requestSingleFreshLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Location permission not granted", Toast.LENGTH_SHORT).show();
            return;
        }

        // Show a spinner while waiting for GPS fix
        ProgressBar waitBar = new ProgressBar(this);
        AlertDialog waitDialog = new AlertDialog.Builder(this)
                .setTitle("Getting your location…")
                .setMessage("Please wait")
                .setView(waitBar)
                .setCancelable(true)
                .create();
        waitDialog.show();

        LocationRequest request = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000L)
                .setMaxUpdates(1)
                .setWaitForAccurateLocation(false) // false = faster on cold GPS
                .setDurationMillis(10000L)          // 10s timeout
                .build();

        // NAMED callback — this is the critical fix for real devices
        LocationCallback singleShotCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
                fusedClient.removeLocationUpdates(this); // safe because 'this' = singleShotCallback
                waitDialog.dismiss();
                if (locationResult.getLastLocation() != null) {
                    currentUserLatLng = new LatLng(
                            locationResult.getLastLocation().getLatitude(),
                            locationResult.getLastLocation().getLongitude());
                    mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(currentUserLatLng, 16f));
                    showReportDialog(currentUserLatLng);
                } else {
                    Toast.makeText(MapActivity.this,
                            "Could not get location. Please enable GPS and try again.",
                            Toast.LENGTH_LONG).show();
                }
            }
        };

        fusedClient.requestLocationUpdates(request, singleShotCallback, getMainLooper())
                .addOnFailureListener(e -> {
                    waitDialog.dismiss();
                    Toast.makeText(this,
                            "Location request failed. Please enable GPS.",
                            Toast.LENGTH_LONG).show();
                });
    }

    // ── Report dialog ─────────────────────────────────────────────────────────
    private void showReportDialog(LatLng tappedLocation) {
        if (mMap == null || tappedLocation == null) {
            Toast.makeText(this, "Map not ready", Toast.LENGTH_SHORT).show();
            return;
        }

        // Reset per-dialog state
        selectedImageUri   = null;
        dialogImagePreview = null;

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(24), dp(16), dp(24), dp(8));

        Spinner spinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, ISSUE_TYPES);
        spinner.setAdapter(adapter);

        EditText editDesc = new EditText(this);
        editDesc.setHint("Description (optional)");
        editDesc.setMinEms(12);
        int pad = dp(8);
        editDesc.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams descParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        descParams.topMargin = dp(12);
        editDesc.setLayoutParams(descParams);

        Button attachImageButton = new Button(this);
        attachImageButton.setText("Attach Image");
        LinearLayout.LayoutParams attachParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        attachParams.topMargin = dp(12);
        attachImageButton.setLayoutParams(attachParams);

        ImageView preview = new ImageView(this);
        preview.setVisibility(View.GONE);
        preview.setAdjustViewBounds(true);
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(120));
        previewParams.topMargin = dp(8);
        preview.setLayoutParams(previewParams);
        dialogImagePreview = preview; // store so imagePickLauncher callback can reach it

        attachImageButton.setOnClickListener(v -> {
            Intent pickIntent = new Intent(Intent.ACTION_PICK,
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            imagePickLauncher.launch(pickIntent); // modern API, no deprecated startActivityForResult
        });

        layout.addView(spinner);
        layout.addView(editDesc);
        layout.addView(attachImageButton);
        layout.addView(preview);

        // Use setPositiveButton(null) + override in setOnShowListener
        // so we control dialog dismiss manually (prevents dismiss on validation failure)
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Report civic issue")
                .setView(layout)
                .setPositiveButton("Submit", null)
                .setNegativeButton("Cancel", (d, w) -> dialogImagePreview = null)
                .create();

        dialog.setOnShowListener(d -> {
            Button submitBtn = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            submitBtn.setOnClickListener(v -> {
                if (FirebaseAuth.getInstance().getCurrentUser() == null) {
                    Toast.makeText(this, "Please log in to report an issue", Toast.LENGTH_SHORT).show();
                    return;
                }
                String userId    = FirebaseAuth.getInstance().getCurrentUser().getUid();
                String type      = ISSUE_TYPES[spinner.getSelectedItemPosition()];
                String desc      = editDesc.getText() != null
                        ? editDesc.getText().toString().trim() : "";
                long   timestamp = System.currentTimeMillis();

                submitBtn.setEnabled(false); // prevent double-submit
                dialog.dismiss();
                dialogImagePreview = null;

                getAddressFromLatLng(tappedLocation, address ->
                        uploadImageAndSave(userId, type, tappedLocation, desc, timestamp, address));
            });
        });

        dialog.show();
    }

    // ── Address resolution (off main thread) ──────────────────────────────────
    private interface AddressCallback {
        void onAddressResolved(String address);
    }

    private void getAddressFromLatLng(LatLng latLng, AddressCallback callback) {
        bgExecutor.execute(() -> {
            String result = "Unknown location";
            try {
                Geocoder geocoder = new Geocoder(this, Locale.getDefault());
                List<Address> addresses =
                        geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1);
                if (addresses != null && !addresses.isEmpty()) {
                    String line = addresses.get(0).getAddressLine(0);
                    if (line != null && !line.trim().isEmpty()) result = line;
                }
            } catch (Exception ignored) { }
            final String resolved = result;
            runOnUiThread(() -> callback.onAddressResolved(resolved));
        });
    }

    // ── Upload & save ─────────────────────────────────────────────────────────
    private void uploadImageAndSave(String userId, String type, LatLng location,
                                    String description, long timestamp, String address) {
        if (selectedImageUri == null) {
            saveReportToFirebase(userId, type, location, description, "", timestamp, address);
            return;
        }

        // ProgressBar inside AlertDialog — replaces deprecated ProgressDialog
        ProgressBar progressBar = new ProgressBar(this);
        AlertDialog progressDialog = new AlertDialog.Builder(this)
                .setTitle("Uploading report…")
                .setView(progressBar)
                .setCancelable(false)
                .create();
        progressDialog.show();

        String storagePath = "reports/" + userId + "/" + timestamp + ".jpg";
        FirebaseStorage.getInstance().getReference().child(storagePath)
                .putFile(selectedImageUri)
                .addOnSuccessListener(taskSnapshot ->
                        taskSnapshot.getStorage().getDownloadUrl()
                                .addOnSuccessListener(uri -> {
                                    progressDialog.dismiss();
                                    saveReportToFirebase(userId, type, location, description,
                                            uri.toString(), timestamp, address);
                                })
                                .addOnFailureListener(e -> {
                                    progressDialog.dismiss();
                                    Toast.makeText(this,
                                            "Image upload failed. Saving without image.",
                                            Toast.LENGTH_SHORT).show();
                                    saveReportToFirebase(userId, type, location, description,
                                            "", timestamp, address);
                                }))
                .addOnFailureListener(e -> {
                    progressDialog.dismiss();
                    Toast.makeText(this,
                            "Image upload failed. Saving without image.",
                            Toast.LENGTH_SHORT).show();
                    saveReportToFirebase(userId, type, location, description,
                            "", timestamp, address);
                });
    }

    private void saveReportToFirebase(String userId, String type, LatLng location,
                                      String description, String imageUrl,
                                      long timestamp, String address) {
        ReportItem report = new ReportItem(
                userId, type,
                location.latitude, location.longitude,
                description, imageUrl,
                timestamp, address, "open");

        reportsRef.push().setValue(report)
                .addOnSuccessListener(unused ->
                        Toast.makeText(this, "Issue reported successfully",
                                Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "Failed to save report: " +
                                        (e.getMessage() != null ? e.getMessage() : "Unknown error"),
                                Toast.LENGTH_LONG).show());
    }

    // ── Firebase real-time listener ───────────────────────────────────────────
    private void observeReports() {
        if (reportsRef == null) return;
        if (reportsListener != null) {
            reportsRef.removeEventListener(reportsListener); // prevent duplicate listener
        }

        reportsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                issueList.clear();
                for (DataSnapshot child : snapshot.getChildren()) {
                    String userId      = child.child("userId").getValue(String.class);
                    String type        = child.child("type").getValue(String.class);
                    Double latitude    = child.child("latitude").getValue(Double.class);
                    Double longitude   = child.child("longitude").getValue(Double.class);
                    String description = child.child("description").getValue(String.class);
                    String imageUrl    = child.child("imageUrl").getValue(String.class);
                    Long   timestamp   = child.child("timestamp").getValue(Long.class);
                    String address     = child.child("address").getValue(String.class);
                    String status      = child.child("status").getValue(String.class);

                    if (type == null || latitude == null || longitude == null) continue;

                    issueList.add(new ReportItem(
                            userId      != null ? userId      : "anonymous",
                            type,
                            latitude, longitude,
                            description != null ? description : "",
                            imageUrl    != null ? imageUrl    : "",
                            timestamp   != null ? timestamp   : 0L,
                            address     != null ? address     : "Unknown location",
                            status      != null ? status      : "open"));
                }
                displayIssues(currentFilter);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(MapActivity.this, "Unable to load reports",
                        Toast.LENGTH_SHORT).show();
            }
        };

        reportsRef.addValueEventListener(reportsListener);
    }

    // ── Map display ───────────────────────────────────────────────────────────
    private void applyFilter(String filterType) {
        currentFilter = filterType;
        displayIssues(currentFilter);
    }

    private void displayIssues(String filterType) {
        if (mMap == null) return;
        mMap.clear();

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            mMap.setMyLocationEnabled(true);
        }

        for (ReportItem issue : issueList) {
            if (issue.getType() == null) continue;
            if (filterType != null && !filterType.equals(issue.getType())) continue;

            mMap.addMarker(new MarkerOptions()
                    .position(new LatLng(issue.getLatitude(), issue.getLongitude()))
                    .title(issue.getType())
                    .snippet(issue.getAddress())
                    .icon(BitmapDescriptorFactory.defaultMarker(
                            getMarkerHueForType(issue.getType()))));
        }
    }

    private float getMarkerHueForType(String type) {
        if (type == null) return BitmapDescriptorFactory.HUE_RED;
        switch (type) {
            case "Garbage": return BitmapDescriptorFactory.HUE_RED;
            case "Pothole": return BitmapDescriptorFactory.HUE_YELLOW;
            case "Traffic": return BitmapDescriptorFactory.HUE_ORANGE;
            case "Noise":   return BitmapDescriptorFactory.HUE_VIOLET;
            default:        return BitmapDescriptorFactory.HUE_RED;
        }
    }

    // ── Auth helper ───────────────────────────────────────────────────────────
    private void promptLogin() {
        new AlertDialog.Builder(this)
                .setTitle("Login Required")
                .setMessage("Please log in to report an issue.")
                .setPositiveButton("Log In", (d, w) ->
                        startActivity(new Intent(this, LoginActivity.class)))
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ── Permission result ─────────────────────────────────────────────────────
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_REQUEST_CODE
                && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            enableMyLocation();
            moveToCurrentLocationOrFallback();
            startLiveLocationUpdates();
        }
    }

    // ── Lifecycle ─────────────────────────────────────────────────────────────
    @Override
    protected void onDestroy() {
        super.onDestroy();
        fusedClient.removeLocationUpdates(liveLocationCallback);
        if (reportsRef != null && reportsListener != null) {
            reportsRef.removeEventListener(reportsListener);
        }
        bgExecutor.shutdown();
    }

    // ── Util ──────────────────────────────────────────────────────────────────
    private int dp(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density + 0.5f);
    }
}