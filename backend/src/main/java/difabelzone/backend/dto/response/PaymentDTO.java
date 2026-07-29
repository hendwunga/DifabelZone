package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Payment details")
public record PaymentDTO(
    @Schema(description = "Payment ID", example = "1")
    Long paymentId,
    @Schema(description = "Payment method", example = "BANK_TRANSFER")
    String paymentMethod,
    @Schema(description = "Payment gateway transaction ID", example = "pi_3Qr5Zx2eZvKYlo2C1xUeD9zN")
    String pgPaymentId,
    @Schema(description = "Payment gateway status", example = "succeeded")
    String pgStatus,
    @Schema(description = "Payment gateway response message", example = "Payment successful")
    String pgResponseMessage,
    @Schema(description = "Payment gateway name", example = "Stripe")
    String pgName
) {}
