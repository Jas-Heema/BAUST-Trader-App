package com.example.bausttrader;

import com.google.firebase.Timestamp;

public class Conversation {
    private String otherUserId;
    private String lastMessage;
    private String otherUserEmail;
    private Timestamp timestamp;

    public Conversation() {}

    public Conversation(String otherUserId, String otherUserEmail, String lastMessage) {
        this.otherUserId = otherUserId;
        this.otherUserEmail = otherUserEmail;
        this.lastMessage = lastMessage;
    }

    public Conversation(String otherUserId, String otherUserEmail, String lastMessage, Timestamp timestamp) {
        this.otherUserId = otherUserId;
        this.otherUserEmail = otherUserEmail;
        this.lastMessage = lastMessage;
        this.timestamp = timestamp;
    }

    public String getOtherUserId() { return otherUserId; }
    public String getLastMessage() { return lastMessage; }
    public String getOtherUserEmail() { return otherUserEmail; }
    public Timestamp getTimestamp() { return timestamp; }
}
