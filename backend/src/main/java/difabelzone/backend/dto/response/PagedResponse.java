package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Generic paginated response wrapper")
public record PagedResponse<T>(
    @Schema(description = "List of items in current page")
    List<T> content,
    @Schema(description = "Current page number (0-indexed)", example = "0")
    int page,
    @Schema(description = "Page size", example = "10")
    int size,
    @Schema(description = "Total items across all pages", example = "100")
    long totalElements,
    @Schema(description = "Total number of pages", example = "10")
    int totalPages,
    @Schema(description = "Whether this is the last page", example = "false")
    boolean last
) {}
