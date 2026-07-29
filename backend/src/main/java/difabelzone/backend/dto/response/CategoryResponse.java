package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Schema(description = "Paginated category list response")
public class CategoryResponse {
     @Schema(description = "List of categories in current page")
     private List<CategoryDTO> content;
     @Schema(description = "Current page number", example = "0")
     private Integer pageNumber;
     @Schema(description = "Page size", example = "10")
     private Integer pageSize;
     @Schema(description = "Total categories across all pages", example = "5")
     private Long totalElements;
     @Schema(description = "Total number of pages", example = "1")
     private Integer totalPages;
     @Schema(description = "Whether this is the last page", example = "true")
     private boolean lastPage;

}
