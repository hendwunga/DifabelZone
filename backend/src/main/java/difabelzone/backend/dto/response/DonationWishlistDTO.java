package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Schema(description = "Donation wishlist/campaign response")
public record DonationWishlistDTO(
    @Schema(description = "Wishlist ID", example = "1")
    Long wishlistId,
    @Schema(description = "Beneficiary user ID", example = "1")
    Long userId,
    @Schema(description = "Beneficiary username", example = "user1")
    String userName,
    @Schema(description = "Campaign title", example = "Need a Wheelchair for Daily Mobility")
    String title,
    @Schema(description = "Campaign story")
    String story,
    @Schema(description = "Campaign image URL")
    String image,
    @Schema(description = "Target amount in IDR", example = "3500000")
    BigDecimal targetAmount,
    @Schema(description = "Amount collected so far in IDR", example = "1200000")
    BigDecimal collectedAmount,
    @Schema(description = "Progress percentage", example = "34.29")
    double progressPercent,
    @Schema(description = "Campaign status: ACTIVE, FUNDED, or CLOSED", example = "ACTIVE")
    String status,
    @Schema(description = "Campaign creation timestamp")
    LocalDateTime createdAt
) {}
