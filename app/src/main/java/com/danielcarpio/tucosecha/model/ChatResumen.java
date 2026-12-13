package com.danielcarpio.tucosecha.model;

import com.google.firebase.Timestamp;

public class ChatResumen {
    private String userId;
    private String userName;
    private String lastMessage;
    private Timestamp lastUpdated;
    private boolean unreadAdmin;

    public ChatResumen() {}

    public ChatResumen(String userId, String userName, String lastMessage, Timestamp lastUpdated, boolean unreadAdmin) {
        this.userId = userId;
        this.userName = userName;
        this.lastMessage = lastMessage;
        this.lastUpdated = lastUpdated;
        this.unreadAdmin = unreadAdmin;
    }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }
    public String getLastMessage() { return lastMessage; }
    public void setLastMessage(String lastMessage) { this.lastMessage = lastMessage; }
    public Timestamp getLastUpdated() { return lastUpdated; }
    public void setLastUpdated(Timestamp lastUpdated) { this.lastUpdated = lastUpdated; }
    public boolean isUnreadAdmin() { return unreadAdmin; }
    public void setUnreadAdmin(boolean unreadAdmin) { this.unreadAdmin = unreadAdmin; }
}
