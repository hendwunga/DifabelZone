package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Chat/Message between users")
public record MessageDTO(
    @Schema(description = "Message ID", example = "1")
    Long messageId,
    @Schema(description = "Sender user ID", example = "1")
    Long senderId,
    @Schema(description = "Sender username", example = "user1")
    String senderName,
    @Schema(description = "Receiver user ID", example = "2")
    Long receiverId,
    @Schema(description = "Receiver username", example = "seller1")
    String receiverName,
    @Schema(description = "Related product ID", example = "1")
    Long productId,
    @Schema(description = "Message content", example = "Apakah produk ini tersedia dalam ukuran besar?")
    String content,
    @Schema(description = "Whether the message has been read", example = "false")
    boolean isRead,
    @Schema(description = "Message timestamp")
    LocalDateTime sentAt
) {}
