package com.example.bloodlink.core.models;

/** Donneur ayant répondu à une demande (fonction SQL interested_donors). phone = null s'il est masqué. */
public class InterestedDonor {
    public String donor_id, first_name, last_name, blood_group, city, phone, responded_at, response_status;
    public Boolean is_available;

    public String fullName(android.content.Context c) {
        String n = ((first_name == null ? "" : first_name) + " " + (last_name == null ? "" : last_name)).trim();
        return n.isEmpty() ? c.getString(com.example.bloodlink.R.string.unknown_donor) : n;
    }
}
