package difabelzone.backend.dto.response;

import difabelzone.backend.entity.OrderStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Order status tracking entry")
public record OrderStatusDTO(
    @Schema(description = "Status entry ID", example = "1")
    Long id,
    @Schema(description = "Order status", example = "ORDER_ACCEPTED")
    OrderStatus status,
    @Schema(description = "Status note", example = "Pesanan telah diterima")
    String note,
    @Schema(description = "When this status was recorded")
    LocalDateTime createdAt
) {}
