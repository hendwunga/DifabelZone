package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Schema(description = "Product response with accessibility attributes and seller DOB badge info")
public class ProductDTO {
     @Schema(description = "Product ID", example = "1")
     private Long productId;
     @Schema(description = "Product name", example = "Adaptive Keyboard")
     private String productName;
     @Schema(description = "Product image URL", example = "/api/v1/images/keyboard.jpg")
     private String image;
     @Schema(description = "Product description", example = "Ergonomic keyboard designed for limited hand mobility")
     private String description;
     @Schema(description = "Available stock quantity", example = "10")
     private Integer quantity;
     @Schema(description = "Original price", example = "250000")
     private BigDecimal price;
     @Schema(description = "Discount amount", example = "50000")
     private BigDecimal discount;
     @Schema(description = "Price after discount", example = "200000")
     private BigDecimal specialPrice;
     @Schema(description = "Flash sale price when an active flash sale covers this product, otherwise null", example = "180000")
     private BigDecimal flashSalePrice;
     @Schema(description = "List of accessibility attributes")
     private List<AccessibilityAttributeDTO> accessibilityAttributes;
     @Schema(description = "Average accessibility rating (1-5)", example = "4.5")
     private Double averageAccessibilityScore;
     @Schema(description = "Average customer rating (1-5)", example = "4.7")
     private Double averageRating;
     @Schema(description = "Seller user ID", example = "2")
     private Long sellerId;
     @Schema(description = "Seller display name", example = "seller1")
     private String sellerName;
     @Schema(description = "Whether seller is Disability-Owned Business verified", example = "true")
     private Boolean sellerIsDisabilityOwned;
     @Schema(description = "Seller disability description for DOB badge", example = "Wheelchair user since 2019, runs accessible clothing brand")
     private String sellerDisabilityDescription;

}
