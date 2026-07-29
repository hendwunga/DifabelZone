package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Individual cart item")
public class CartItemDTO {
     @Schema(description = "Cart item ID", example = "1")
     private Long cartItemId;
     @Schema(description = "Parent cart")
     private CartDTO cart;
     @Schema(description = "Product details")
     private ProductDTO productDTO;
     @Schema(description = "Quantity added", example = "2")
     private Integer quantity;
     @Schema(description = "Discount applied", example = "10000")
     private BigDecimal discount;
     @Schema(description = "Price per unit", example = "90000")
     private BigDecimal productPrice;
}
