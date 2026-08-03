package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Payment proof (bank transfer) details")
public record PaymentProofDTO(
    @Schema(description = "Proof ID", example = "1")
    Long proofId,
    @Schema(description = "Related order ID", example = "1")
    Long orderId,
    @Schema(description = "Proof image URL", example = "/api/v1/images/proofs/abc.jpg")
    String imageUrl,
    @Schema(description = "User notes about the transfer", example = "Transfer BCA 500000")
    String notes,
    @Schema(description = "Submission time", example = "2026-08-03T10:00:00")
    LocalDateTime submittedAt,
    @Schema(description = "Verification status", example = "PENDING")
    String status,
    @Schema(description = "Admin review note", example = "Transfer confirmed")
    String reviewNote,
    @Schema(description = "Review time", example = "2026-08-03T10:30:00")
    LocalDateTime reviewedAt
) {}
