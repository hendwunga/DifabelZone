package difabelzone.backend.entity;

public enum OrderStatus {
     PENDING_PAYMENT("Pending Payment"),
     ORDER_ACCEPTED("Order Accepted"),
     PROCESSING("Processing"),
     SHIPPED("Shipped"),
     OUT_FOR_DELIVERY("Out for Delivery"),
     DELIVERED("Delivered"),
     CANCELLED("Cancelled");

     private final String displayName;

     OrderStatus(String displayName) {
          this.displayName = displayName;
     }

     public String getDisplayName() {
          return displayName;
     }

     public static OrderStatus fromDisplayName(String status) {
          for (OrderStatus orderStatus : values()) {
               if (orderStatus.displayName.equalsIgnoreCase(status)
                       || orderStatus.displayName.replace(" ", "").equalsIgnoreCase(status.replace(" ", ""))) {
                    return orderStatus;
               }
          }
          throw new IllegalArgumentException("Invalid order status: " + status
                  + ". Valid statuses: ORDER_ACCEPTED, PROCESSING, SHIPPED, OUT_FOR_DELIVERY, DELIVERED, CANCELLED");
     }
}
