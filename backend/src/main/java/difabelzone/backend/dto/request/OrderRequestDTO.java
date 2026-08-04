package difabelzone.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Place order request payload")
public record OrderRequestDTO(
    @Schema(description = "Saved address ID for shipping", example = "1")
    Long addressId,
    @Schema(description = "Payment method", example = "BANK_TRANSFER")
    String paymentMethod,
    @Schema(description = "Payment gateway name", example = "Stripe")
    String pgName,
    @Schema(description = "Payment gateway transaction ID", example = "pi_3Qr5Zx2eZvKYlo2C1xUeD9zN")
    String pgPaymentId,
    @Schema(description = "Payment gateway status", example = "succeeded")
    String pgStatus,
    @Schema(description = "Payment gateway response message", example = "Payment successful")
    String pgResponseMessage,
    @Schema(description = "Coupon code to apply, if any", example = "DISABEL10")
    String couponCode
) {}
