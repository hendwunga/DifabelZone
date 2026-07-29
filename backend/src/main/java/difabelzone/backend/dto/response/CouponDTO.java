package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Discount coupon")
public record CouponDTO(
    @Schema(description = "Coupon ID", example = "1")
    Long couponId,
    @Schema(description = "Coupon code", example = "DISABEL10")
    String code,
    @Schema(description = "Discount percentage", example = "10.0")
    Double discountPercent,
    @Schema(description = "Maximum discount amount in IDR", example = "50000")
    Double maxDiscount,
    @Schema(description = "Minimum purchase amount in IDR", example = "100000")
    Double minPurchase,
    @Schema(description = "Coupon expiry date", example = "2026-12-31")
    String expiresAt,
    @Schema(description = "Whether the coupon is active", example = "true")
    boolean isActive
) {}
