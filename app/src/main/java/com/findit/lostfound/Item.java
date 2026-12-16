package com.findit.lostfound;

public class Item {
    public static final String LOST = "LOST";
    public static final String FOUND = "FOUND";
    public long id;
    public String type;
    public String title;
    public String category;
    public String description;
    public String location;
    public String date;
    public String contact;
    public String photoPath;
    public boolean resolved;

    public boolean isLost() { return LOST.equals(type); }
}
