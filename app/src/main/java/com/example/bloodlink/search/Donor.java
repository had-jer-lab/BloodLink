package com.example.bloodlink.search;

public class Donor {
    public String id, name, bloodType, city, phone;
    public boolean available;
    public boolean showPhone = true;

    public Donor(String name, String bloodType, String city, String phone, boolean available) {
        this.name = name;
        this.bloodType = bloodType;
        this.city = city;
        this.phone = phone;
        this.available = available;
    }

    public String getInitials() {
        String[] p = name.trim().split(" ");
        String s = "" + (p[0].isEmpty() ? "?" : p[0].charAt(0));
        if (p.length > 1 && !p[1].isEmpty()) s += p[1].charAt(0);
        return s.toUpperCase();
    }
}
