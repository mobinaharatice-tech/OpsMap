package com.opsmap.models;

import java.io.Serializable;

public class User implements Serializable {
    private String username;
    private String password;
    private String role;
    private boolean isOnline;

    public User(String username, String password, String role) {
        this.username = username;
        this.password = password;
        this.role = role;
        this.isOnline = false;
    }

    public User(String username, String role, boolean isOnline) {
        this.username = username;
        this.role = role;
        this.isOnline = isOnline;
        this.password = null;
    }

    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public String getRole() { return role; }
    public boolean isOnline() { return isOnline; }

    public void setOnline(boolean online) { isOnline = online; }
    public void setRole(String role) { this.role = role; }

    @Override
    public String toString() {
        return username + " - " + role;
    }

    public String getDisplayName() {
        String roleIcon = getRoleIcon();
        return username + " " + roleIcon + " " + role;
    }

    private String getRoleIcon() {
        switch (role) {
            case "Commander": return "👑";
            case "Operations Manager": return "⚙️";
            case "Team Member": return "🔹";
            case "Recon": return "🔭";
            case "Medic": return "⚕️";
            default: return "👤";
        }
    }
}