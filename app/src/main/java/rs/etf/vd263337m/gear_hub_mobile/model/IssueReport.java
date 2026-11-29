package rs.etf.vd263337m.gear_hub_mobile.model;

public class IssueReport {
    public String id;
    public String equipmentId;
    public String rentalId;
    public String reportedByUserId;
    public String reportedAt;
    public String description;
    public String photoUrl;
    public String status;        // "OPEN", "IN_PROGRESS", "RESOLVED"
    public String adminDecision; // "PENDING", "SENT_TO_MAINTENANCE", ...
    public String adminNote;
    public String resolvedAt;
}
