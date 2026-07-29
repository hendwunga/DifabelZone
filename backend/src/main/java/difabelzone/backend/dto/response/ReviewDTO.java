package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Product review")
public record ReviewDTO(
    @Schema(description = "Review ID", example = "1")
    Long reviewId,
    @Schema(description = "Product rating (1-5)", example = "4")
    @NotNull @Min(1) @Max(5) Integer rating,
    @Schema(description = "Review comment", example = "Bagus banget, aksesibel untuk kursi roda")
    @NotBlank String comment,
    @Schema(description = "Accessibility rating (1-5)", example = "5")
    @Min(1) @Max(5) Integer accessibilityRating,
    @Schema(description = "Reviewer name", example = "user1")
    String userName,
    @Schema(description = "Reviewed product ID", example = "1")
    Long productId
) {}
