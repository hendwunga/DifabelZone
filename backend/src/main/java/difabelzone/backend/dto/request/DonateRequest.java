package difabelzone.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Schema(description = "Donation request payload")
public record DonateRequest(
    @Schema(description = "Donation amount in IDR", example = "50000")
    @NotNull @Positive BigDecimal amount,
    @Schema(description = "Optional message from donor", example = "Semangat terus!")
    @Size(max = 500) String message
) {}
