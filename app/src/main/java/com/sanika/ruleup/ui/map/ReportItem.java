package com.sanika.ruleup.ui.map;

public class ReportItem {
    private String userId;
    private String type;
    private double latitude;
    private double longitude;
    private String description;
    private String imageUrl;
    private long timestamp;
    private String address;
    private String status;

    // Required no-arg constructor for Firebase deserialization
    public ReportItem() {}

    public ReportItem(String userId, String type, double latitude, double longitude,
                      String description, String imageUrl, long timestamp,
                      String address, String status) {
        this.userId      = userId;
        this.type        = type;
        this.latitude    = latitude;
        this.longitude   = longitude;
        this.description = description;
        this.imageUrl    = imageUrl;
        this.timestamp   = timestamp;
        this.address     = address;
        this.status      = status;
    }

    public String getUserId()      { return userId; }
    public String getType()        { return type; }
    public double getLatitude()    { return latitude; }
    public double getLongitude()   { return longitude; }
    public String getDescription() { return description; }
    public String getImageUrl()    { return imageUrl; }
    public long   getTimestamp()   { return timestamp; }
    public String getAddress()     { return address; }
    public String getStatus()      { return status; }

    public void setUserId(String v)      { userId = v; }
    public void setType(String v)        { type = v; }
    public void setLatitude(double v)    { latitude = v; }
    public void setLongitude(double v)   { longitude = v; }
    public void setDescription(String v) { description = v; }
    public void setImageUrl(String v)    { imageUrl = v; }
    public void setTimestamp(long v)     { timestamp = v; }
    public void setAddress(String v)     { address = v; }
    public void setStatus(String v)      { status = v; }
}