package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Coupon applied result")
public record CouponAppliedDTO(
    @Schema(description = "Coupon code", example = "DISABEL10")
    String couponCode,
    @Schema(description = "Discount percentage", example = "10.0")
    Double discountPercent,
    @Schema(description = "Calculated discount amount in IDR", example = "25000")
    BigDecimal discountAmount,
    @Schema(description = "Final total after discount in IDR", example = "225000")
    BigDecimal finalTotal
) {}
