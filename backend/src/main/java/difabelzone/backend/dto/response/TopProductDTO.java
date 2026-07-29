package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Top-selling product in dashboard stats")
public record TopProductDTO(
    @Schema(description = "Product ID", example = "1")
    Long productId,
    @Schema(description = "Product name", example = "Adaptive Keyboard")
    String productName,
    @Schema(description = "Total units sold", example = "150")
    Long totalSold,
    @Schema(description = "Total revenue from this product in IDR", example = "15000000")
    BigDecimal revenue
) {}
