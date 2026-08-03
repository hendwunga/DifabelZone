package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Midtrans transaction status")
public record MidtransTransactionStatusDTO(
    @Schema(description = "Order ID", example = "1")
    Long orderId,
    @Schema(description = "Midtrans transaction status", example = "settlement")
    String transactionStatus,
    @Schema(description = "Payment type used", example = "bank_transfer")
    String paymentType,
    @Schema(description = "Midtrans transaction ID", example = "a1b2c3d4-...")
    String pgPaymentId,
    @Schema(description = "Human readable status message", example = "Transaction is settlement")
    String message
) {}
