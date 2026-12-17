package com.example.bloodlink.core.models;

public class RequestItem {
    public String id, user_id, hospital, blood_group, city, urgency, message, status, created_at, contact_phone, needed_by;
    public int quantity;

    /** Demande encore ouverte mais dont la date limite est depassee. */
    public boolean isExpired() {
        return "en_attente".equals(status) && needed_by != null && com.example.bloodlink.core.TimeUtils.isPast(needed_by);
    }
    /** Demande qu'on peut encore terminer ou annuler. */
    public boolean isOpen() { return "en_attente".equals(status) || "accepte".equals(status); }
}
