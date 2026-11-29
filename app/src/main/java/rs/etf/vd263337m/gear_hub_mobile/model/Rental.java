package rs.etf.vd263337m.gear_hub_mobile.model;

public class Rental {
    public String id;
    public String equipmentId;
    public String userId;
    public String reservedStart;
    public String reservedEnd;
    public String actualStart;
    public String actualEnd;
    public int hourlyRate;
    public Integer totalPrice;
    public String status; // "RESERVED", "ACTIVE", "COMPLETED"
    public String returnPhotoUrl;
}
