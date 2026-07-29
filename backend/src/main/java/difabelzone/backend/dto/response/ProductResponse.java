package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Paginated product list response")
public class ProductResponse {
     @Schema(description = "List of products in current page")
     private List<ProductDTO> content;
     @Schema(description = "Current page number", example = "0")
     private Integer pageNumber;
     @Schema(description = "Page size", example = "10")
     private Integer pageSize;
     @Schema(description = "Total products across all pages", example = "25")
     private Long totalElements;
     @Schema(description = "Total number of pages", example = "3")
     private Integer totalPages;
     @Schema(description = "Whether this is the last page", example = "false")
     private boolean lastPage;

}
