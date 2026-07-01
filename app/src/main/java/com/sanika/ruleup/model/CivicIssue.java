package com.sanika.ruleup.model;

import com.google.android.gms.maps.model.LatLng;

public class CivicIssue {
    public String type;
    public LatLng location;
    public String description;
    public long timestamp;

    public CivicIssue(String type, LatLng location, String description, long timestamp) {
        this.type = type;
        this.location = location;
        this.description = description;
        this.timestamp = timestamp;
    }
}
