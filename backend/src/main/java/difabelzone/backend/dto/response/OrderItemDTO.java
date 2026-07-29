package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Order item details")
public record OrderItemDTO(
    @Schema(description = "Order item ID", example = "1")
    Long orderItemId,
    @Schema(description = "Product details at time of order")
    ProductDTO product,
    @Schema(description = "Quantity purchased", example = "2")
    Integer quantity,
    @Schema(description = "Discount applied per item", example = "10000")
    BigDecimal discount,
    @Schema(description = "Price paid per item after discount", example = "90000")
    BigDecimal orderedProductPrice
) {}
