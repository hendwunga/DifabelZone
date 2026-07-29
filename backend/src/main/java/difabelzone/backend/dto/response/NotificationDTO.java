package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Notification response")
public record NotificationDTO(
    @Schema(description = "Notification ID", example = "1")
    Long notificationId,
    @Schema(description = "Notification message", example = "Order #1 has been placed successfully!")
    String message,
    @Schema(description = "Notification type: ORDER, SYSTEM", example = "ORDER")
    String type,
    @Schema(description = "Whether the notification has been read", example = "false")
    boolean isRead,
    @Schema(description = "Notification creation timestamp")
    LocalDateTime createdAt
) {}
