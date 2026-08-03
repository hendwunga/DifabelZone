package difabelzone.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Schema(description = "Quote payload for a custom order (admin/artisan)")
public record CustomOrderQuoteRequest(
    @Schema(description = "Price quoted for the custom order", example = "1200000")
    @NotNull @Positive BigDecimal quotedPrice,
    @Schema(description = "Note explaining the quote", example = "Included batik tulis process and natural dyes")
    @Size(max = 500) String quoteNote
) {}
