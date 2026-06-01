package com.example.bausttrader;

import com.google.firebase.Timestamp;

public class Complaint {
    private String complaintId;
    private String reporterId;
    private String reportedUserId;
    private String productId;
    private String reason;
    private Timestamp timestamp;
    private String status; // e.g., "Pending", "Resolved"

    public Complaint() {
        // Required for Firebase
    }

    public Complaint(String complaintId, String reporterId, String reportedUserId, String productId, String reason, Timestamp timestamp) {
        this.complaintId = complaintId;
        this.reporterId = reporterId;
        this.reportedUserId = reportedUserId;
        this.productId = productId;
        this.reason = reason;
        this.timestamp = timestamp;
        this.status = "Pending";
    }

    public String getComplaintId() { return complaintId; }
    public void setComplaintId(String complaintId) { this.complaintId = complaintId; }
    public String getReporterId() { return reporterId; }
    public void setReporterId(String reporterId) { this.reporterId = reporterId; }
    public String getReportedUserId() { return reportedUserId; }
    public void setReportedUserId(String reportedUserId) { this.reportedUserId = reportedUserId; }
    public String getProductId() { return productId; }
    public void setProductId(String productId) { this.productId = productId; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public Timestamp getTimestamp() { return timestamp; }
    public void setTimestamp(Timestamp timestamp) { this.timestamp = timestamp; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
