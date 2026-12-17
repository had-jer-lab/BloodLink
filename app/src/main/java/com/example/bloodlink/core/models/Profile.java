package com.example.bloodlink.core.models;

public class Profile {
    public String id, first_name, last_name, email, phone, blood_group, city, avatar_url;
    public Boolean is_available;

    public String fullName(android.content.Context c) {
        String n = ((first_name == null ? "" : first_name) + " " + (last_name == null ? "" : last_name)).trim();
        return n.isEmpty() ? c.getString(com.example.bloodlink.R.string.unknown_user) : n;
    }
    public String initials() {
        String a = (first_name == null || first_name.isEmpty()) ? "" : first_name.substring(0, 1);
        String b = (last_name == null || last_name.isEmpty()) ? "" : last_name.substring(0, 1);
        String s = (a + b).toUpperCase();
        return s.isEmpty() ? "?" : s;
    }
}
