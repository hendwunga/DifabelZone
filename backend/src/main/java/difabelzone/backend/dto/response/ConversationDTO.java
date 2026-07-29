package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Conversation summary for chat list")
public record ConversationDTO(
    @Schema(description = "Other participant's user ID", example = "2")
    Long userId,
    @Schema(description = "Other participant's username", example = "seller1")
    String userName,
    @Schema(description = "Related product ID", example = "1")
    Long productId,
    @Schema(description = "Product name", example = "Adaptive Keyboard")
    String productName,
    @Schema(description = "Last message preview", example = "Apakah masih tersedia?")
    String lastMessage,
    @Schema(description = "Last message timestamp", example = "2 menit yang lalu")
    String lastMessageTime,
    @Schema(description = "Unread message count", example = "3")
    long unreadCount
) {}
