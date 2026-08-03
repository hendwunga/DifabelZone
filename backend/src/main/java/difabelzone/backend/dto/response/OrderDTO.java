package difabelzone.backend.dto.response;

import difabelzone.backend.entity.OrderStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Schema(description = "Order response")
public record OrderDTO(
    @Schema(description = "Order ID", example = "1")
    Long orderId,
    @Schema(description = "Customer email", example = "user1@example.com")
    String email,
    @Schema(description = "List of ordered items")
    List<OrderItemDTO> orderItems,
    @Schema(description = "Order placement date")
    LocalDate orderDate,
    @Schema(description = "Payment details")
    PaymentDTO payment,
    @Schema(description = "Total order amount in IDR after discount", example = "180000")
    BigDecimal totalAmount,
    @Schema(description = "Applied coupon code, if any", example = "DISABEL10")
    String couponCode,
    @Schema(description = "Coupon discount amount in IDR, if any", example = "20000")
    BigDecimal couponDiscount,
    @Schema(description = "Order status", example = "ORDER_ACCEPTED")
    OrderStatus orderStatus,
    @Schema(description = "Shipping address ID", example = "1")
    Long addressId
) {}
