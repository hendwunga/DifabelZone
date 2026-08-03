package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Summary of a Midtrans reconciliation run")
public record MidtransReconciliationDTO(
        @Schema(description = "Number of pending orders checked", example = "3")
        int ordersChecked,
        @Schema(description = "Number of orders whose payment status changed from PENDING", example = "1")
        int ordersUpdated,
        @Schema(description = "Number of pending donations checked", example = "2")
        int donationsChecked,
        @Schema(description = "Number of donations whose payment status changed from PENDING", example = "1")
        int donationsUpdated,
        @Schema(description = "Number of errors encountered during reconciliation", example = "0")
        int errors) {
}
