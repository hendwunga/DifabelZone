package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Product category")
public record CategoryDTO(
    @Schema(description = "Category ID", example = "1")
    Long categoryId,
    @Schema(description = "Category name", example = "Electronics")
    String categoryName
) {}
