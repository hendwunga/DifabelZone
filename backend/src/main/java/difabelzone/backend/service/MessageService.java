package difabelzone.backend.service;

import difabelzone.backend.dto.response.ConversationDTO;
import difabelzone.backend.dto.response.MessageDTO;
import difabelzone.backend.dto.response.PagedResponse;

import java.util.List;

public interface MessageService {
     MessageDTO sendMessage(Long senderId, Long receiverId, Long productId, String content);
     List<MessageDTO> getConversation(Long user1Id, Long user2Id, Long productId);
     List<ConversationDTO> getConversations(Long userId);
     PagedResponse<ConversationDTO> getConversationsPaginated(Long userId, int page, int size, String sortBy, String sortOrder);
     long getUnreadCount(Long userId);
     void markAsRead(Long messageId);
}
