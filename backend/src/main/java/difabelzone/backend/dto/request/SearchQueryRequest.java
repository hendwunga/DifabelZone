package difabelzone.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "A search query to be recorded in the user's history")
public record SearchQueryRequest(
        @Schema(description = "The search query", example = "batik tulis")
        @NotBlank(message = "query must not be blank")
        String query
) {}
