package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Custom order status history entry")
public record CustomOrderStatusHistoryDTO(
    @Schema(description = "History entry ID", example = "1") Long id,
    @Schema(description = "Status at this point", example = "QUOTED") String status,
    @Schema(description = "Optional note") String note,
    @Schema(description = "When this status was recorded") LocalDateTime createdAt
) {}
