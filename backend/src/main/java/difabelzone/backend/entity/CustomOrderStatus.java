package difabelzone.backend.entity;

public enum CustomOrderStatus {
    PENDING("Pending"),
    QUOTED("Quoted"),
    ACCEPTED("Accepted"),
    IN_PRODUCTION("In Production"),
    COMPLETED("Completed"),
    REJECTED("Rejected"),
    CANCELLED("Cancelled");

    private final String displayName;

    CustomOrderStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
