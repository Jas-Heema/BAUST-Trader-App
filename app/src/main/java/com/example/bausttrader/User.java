package com.example.bausttrader;

public class User {
    private String userId;
    private String username;
    private String email;
    private String fullName;
    private String bio;
    private String profilePicUrl;
    private boolean usernameChanged = false;
    private boolean blocked = false;
    private String role = "user"; // "user" or "admin"

    public User() {
        // Required for Firebase
    }

    public User(String userId, String username, String email, String fullName) {
        this.userId = userId;
        this.username = username;
        this.email = email;
        this.fullName = fullName;
        this.bio = "";
        this.profilePicUrl = "";
        this.usernameChanged = false;
        this.blocked = false;
        this.role = "user";
    }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public String getProfilePicUrl() { return profilePicUrl; }
    public void setProfilePicUrl(String profilePicUrl) { this.profilePicUrl = profilePicUrl; }
    public boolean isUsernameChanged() { return usernameChanged; }
    public void setUsernameChanged(boolean usernameChanged) { this.usernameChanged = usernameChanged; }
    public boolean isBlocked() { return blocked; }
    public void setBlocked(boolean blocked) { this.blocked = blocked; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public boolean isAdmin() { return "admin".equals(role); }
}
