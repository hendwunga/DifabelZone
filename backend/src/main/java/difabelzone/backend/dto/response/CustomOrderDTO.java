package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "Custom order response")
public record CustomOrderDTO(
    @Schema(description = "Custom order ID", example = "1") Long customOrderId,
    @Schema(description = "Customer user ID", example = "3") Long customerId,
    @Schema(description = "Customer username", example = "user1") String customerName,
    @Schema(description = "Base product ID if any", example = "3") Long productId,
    @Schema(description = "Base product name if any", example = "Batik Parang Sogan") String productName,
    @Schema(description = "Title of the custom order") String title,
    @Schema(description = "Design description") String description,
    @Schema(description = "Requested size", example = "M") String size,
    @Schema(description = "Requested quantity", example = "1") Integer quantity,
    @Schema(description = "Maximum budget in IDR", example = "1500000") BigDecimal budgetMax,
    @Schema(description = "Reference image URL") String referenceImage,
    @Schema(description = "Preferred delivery date") LocalDate estimatedDeliveryDate,
    @Schema(description = "Quoted price in IDR", example = "1200000") BigDecimal quotedPrice,
    @Schema(description = "Note accompanying the quote") String quoteNote,
    @Schema(description = "Status: PENDING, QUOTED, ACCEPTED, IN_PRODUCTION, COMPLETED, REJECTED, CANCELLED", example = "PENDING") String status,
    @Schema(description = "Creation timestamp") LocalDateTime createdAt,
    @Schema(description = "Full status history") List<CustomOrderStatusHistoryDTO> statusHistory
) {}
