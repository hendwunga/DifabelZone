package difabelzone.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Status update payload for a custom order (admin/artisan)")
public record CustomOrderStatusRequest(
    @Schema(description = "Target status: IN_PRODUCTION or COMPLETED", example = "IN_PRODUCTION")
    @NotBlank @Pattern(regexp = "IN_PRODUCTION|COMPLETED", message = "Status must be IN_PRODUCTION or COMPLETED")
    String status,
    @Schema(description = "Optional note about the status change", example = "Batik is currently being hand-drawn")
    @Size(max = 500) String note
) {}
