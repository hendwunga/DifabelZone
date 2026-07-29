package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Shopping cart contents")
public class CartDTO {
     @Schema(description = "Cart ID", example = "1")
     private Long cartId;
     @Schema(description = "Total cart price", example = "250000")
     private BigDecimal totalPrice = BigDecimal.ZERO;
     @Schema(description = "List of products in cart")
     private List<ProductDTO> products = new ArrayList<>();
}
