package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Flash sale response")
public record FlashSaleDTO(
    @Schema(description = "Flash sale ID", example = "1")
    Long flashSaleId,
    @Schema(description = "Flash sale title", example = "Hari Belanja Disabilitas")
    String title,
    @Schema(description = "Discount percentage", example = "50.0")
    Double discountPercent,
    @Schema(description = "Sale start time")
    LocalDateTime startsAt,
    @Schema(description = "Sale end time")
    LocalDateTime endsAt,
    @Schema(description = "Whether the flash sale is currently active", example = "true")
    boolean isActive,
    @Schema(description = "Discounted product ID", example = "1")
    Long productId,
    @Schema(description = "Discounted product name", example = "Adaptive Keyboard")
    String productName
) {}
