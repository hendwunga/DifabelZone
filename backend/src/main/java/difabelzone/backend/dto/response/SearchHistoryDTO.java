package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Saved search query entry")
public record SearchHistoryDTO(
    @Schema(description = "Search entry ID", example = "1")
    Long searchId,
    @Schema(description = "The search query", example = "batik tulis")
    String query,
    @Schema(description = "When the search was performed")
    LocalDateTime searchedAt
) {}
