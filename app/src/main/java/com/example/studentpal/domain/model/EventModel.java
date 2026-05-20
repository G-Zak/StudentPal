package com.example.studentpal.domain.model;

/** Lightweight event data object from Eventbrite API. */
public class EventModel {

    private String id;
    private String title;
    private String description;
    private String startDateTime;   // ISO-8601 string
    private String startFormatted;  // Human-readable e.g. "Wed, 15 May · 18:00"
    private String venueName;
    private String venueAddress;
    private String url;             // Eventbrite event page URL
    private boolean isFree;
    private String price;           // e.g. "From 50 MAD"
    private int    attendeeCount;
    private String categoryId;      // Eventbrite category ID
    private String categoryName;    // Resolved category name

    public EventModel() {}

    // ── Getters / Setters ────────────────────────────────────────────────
    public String getId()               { return id; }
    public void   setId(String v)       { id = v; }
    public String getTitle()            { return title; }
    public void   setTitle(String v)    { title = v; }
    public String getDescription()      { return description; }
    public void   setDescription(String v) { description = v; }
    public String getStartDateTime()    { return startDateTime; }
    public void   setStartDateTime(String v) { startDateTime = v; }
    public String getStartFormatted()   { return startFormatted; }
    public void   setStartFormatted(String v) { startFormatted = v; }
    public String getVenueName()        { return venueName; }
    public void   setVenueName(String v) { venueName = v; }
    public String getVenueAddress()     { return venueAddress; }
    public void   setVenueAddress(String v) { venueAddress = v; }
    public String getUrl()              { return url; }
    public void   setUrl(String v)      { url = v; }
    public boolean isFree()             { return isFree; }
    public void   setFree(boolean v)    { isFree = v; }
    public String getPrice()            { return price; }
    public void   setPrice(String v)    { price = v; }
    public int    getAttendeeCount()    { return attendeeCount; }
    public void   setAttendeeCount(int v) { attendeeCount = v; }
    public String getCategoryId()       { return categoryId; }
    public void   setCategoryId(String v) { categoryId = v; }
    public String getCategoryName()     { return categoryName; }
    public void   setCategoryName(String v) { categoryName = v; }
}
