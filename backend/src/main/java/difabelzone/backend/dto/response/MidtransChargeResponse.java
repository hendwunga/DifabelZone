package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Midtrans Snap charge response")
public record MidtransChargeResponse(
    @Schema(description = "Order ID", example = "1")
    Long orderId,
    @Schema(description = "Snap token used to open the Midtrans payment page", example = "3a2b4c...")
    String snapToken,
    @Schema(description = "Redirect URL of the Midtrans payment page", example = "https://app.sandbox.midtrans.com/snap/v4/transactions/...")
    String redirectUrl,
    @Schema(description = "Amount to be paid in IDR", example = "180000")
    BigDecimal grossAmount
) {}
