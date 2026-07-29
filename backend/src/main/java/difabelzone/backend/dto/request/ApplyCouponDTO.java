package difabelzone.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Apply coupon request payload")
public record ApplyCouponDTO(
    @Schema(description = "Coupon code", example = "DISABEL10")
    String code,
    @Schema(description = "Current cart total for validation", example = "250000")
    Double cartTotal
) {}
