package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Generic API status response")
public record APIResponse(
    @Schema(description = "Response message", example = "Product deleted successfully")
    String message,
    @Schema(description = "Operation status", example = "true")
    boolean status
) {}
