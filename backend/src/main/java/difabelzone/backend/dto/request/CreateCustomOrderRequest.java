package difabelzone.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "Create custom order request payload")
public record CreateCustomOrderRequest(
    @Schema(description = "Optional base product ID the custom design is based on", example = "3")
    Long productId,
    @Schema(description = "Short title of the custom order", example = "Custom Batik Kebaya with Parang Motif")
    @NotBlank @Size(min = 3, max = 200) String title,
    @Schema(description = "Detailed design request: motif, colors, material, personalization", example = "I want a kebaya with parang rusak motif in dark blue and gold, size M")
    @NotBlank @Size(min = 10, max = 2000) String description,
    @Schema(description = "Garment size requested", example = "M")
    @NotBlank @Size(max = 50) String size,
    @Schema(description = "Number of items requested", example = "1")
    @NotNull @Positive @Max(100) Integer quantity,
    @Schema(description = "Maximum budget the customer is willing to spend", example = "1500000")
    @Positive BigDecimal budgetMax,
    @Schema(description = "Reference image URL for the design inspiration", example = "https://example.com/reference.jpg")
    @Size(max = 500) String referenceImage,
    @Schema(description = "Preferred delivery date", example = "2026-09-01")
    LocalDate estimatedDeliveryDate
) {}
