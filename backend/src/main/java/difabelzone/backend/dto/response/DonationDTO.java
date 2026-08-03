package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Schema(description = "Donation transaction response")
public record DonationDTO(
    @Schema(description = "Donation ID", example = "1")
    Long donationId,
    @Schema(description = "Target wishlist ID", example = "1")
    Long wishlistId,
    @Schema(description = "Donor user ID", example = "2")
    Long donorId,
    @Schema(description = "Donor username", example = "donor1")
    String donorName,
    @Schema(description = "Donation amount in IDR", example = "50000")
    BigDecimal amount,
    @Schema(description = "Optional donor message", example = "Semangat terus!")
    String message,
    @Schema(description = "Donation timestamp")
    LocalDateTime donatedAt,
    @Schema(description = "Payment status", example = "PENDING")
    String status
) {}
