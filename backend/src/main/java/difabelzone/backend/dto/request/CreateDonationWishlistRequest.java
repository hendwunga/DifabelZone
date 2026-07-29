package difabelzone.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Schema(description = "Create donation wishlist request payload")
public record CreateDonationWishlistRequest(
    @Schema(description = "Title of the donation campaign", example = "Need a Wheelchair for Daily Mobility")
    @NotBlank @Size(min = 5, max = 200) String title,
    @Schema(description = "Story explaining why donations are needed", example = "I am a polio survivor and my current wheelchair is broken...")
    @NotBlank @Size(min = 20, max = 2000) String story,
    @Schema(description = "Target amount to raise in IDR", example = "3500000")
    @NotNull @Positive BigDecimal targetAmount
) {}
