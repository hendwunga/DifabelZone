package difabelzone.backend.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import difabelzone.backend.config.WebSocketSessionManager;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.entity.Message;
import difabelzone.backend.entity.Product;
import difabelzone.backend.entity.User;
import difabelzone.backend.dto.response.ConversationDTO;
import difabelzone.backend.dto.response.MessageDTO;
import difabelzone.backend.dto.response.PagedResponse;
import difabelzone.backend.repository.MessageRepository;
import difabelzone.backend.repository.ProductRepository;
import difabelzone.backend.repository.UserRepository;
import org.modelmapper.ModelMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;
import difabelzone.backend.service.MessageService;

@Service
public class MessageServiceImpl implements MessageService {

     private static final Logger log = LoggerFactory.getLogger(MessageServiceImpl.class);

     private final MessageRepository messageRepository;
     private final UserRepository userRepository;
     private final ProductRepository productRepository;
     private final ModelMapper modelMapper;
     private final WebSocketSessionManager sessionManager;
     private final ObjectMapper objectMapper;

     public MessageServiceImpl(MessageRepository messageRepository, UserRepository userRepository,
                               ProductRepository productRepository, ModelMapper modelMapper,
                               WebSocketSessionManager sessionManager, ObjectMapper objectMapper) {
          this.messageRepository = messageRepository;
          this.userRepository = userRepository;
          this.productRepository = productRepository;
          this.modelMapper = modelMapper;
          this.sessionManager = sessionManager;
          this.objectMapper = objectMapper;
     }

     @Override
     public MessageDTO sendMessage(Long senderId, Long receiverId, Long productId, String content) {
          User sender = userRepository.findById(senderId)
                  .orElseThrow(() -> new ResourceNotFoundException("User", "userId", senderId));
          User receiver = userRepository.findById(receiverId)
                  .orElseThrow(() -> new ResourceNotFoundException("User", "userId", receiverId));

          Product product = null;
          if (productId != null) {
               product = productRepository.findById(productId)
                       .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));
          }

          Message message = new Message();
          message.setSender(sender);
          message.setReceiver(receiver);
          message.setProduct(product);
          message.setContent(content);
          message.setRead(false);

          Message saved = messageRepository.save(message);
          MessageDTO dto = mapToDTO(saved);
          pushRealTime(dto);
          return dto;
     }

     private void pushRealTime(MessageDTO dto) {
          try {
               String json = objectMapper.writeValueAsString(Map.of(
                       "type", "CHAT_MESSAGE",
                       "message", dto
               ));
               sessionManager.sendToUser(dto.senderId(), json);
               sessionManager.sendToUser(dto.receiverId(), json);
          } catch (Exception e) {
               log.warn("Failed to push chat message via WS", e);
          }
     }

     @Override
     public List<MessageDTO> getConversation(Long user1Id, Long user2Id, Long productId) {
          List<Message> messages = messageRepository.findConversation(user1Id, user2Id);

          if (productId != null) {
               messages = messages.stream()
                       .filter(m -> m.getProduct() != null && m.getProduct().getProductId().equals(productId))
                       .toList();
          }

          return messages.stream().map(this::mapToDTO).toList();
     }

     @Override
     public List<ConversationDTO> getConversations(Long userId) {
          return buildConversations(userId);
     }

     @Override
     public PagedResponse<ConversationDTO> getConversationsPaginated(Long userId, int page, int size, String sortBy, String sortOrder) {
          List<ConversationDTO> allConversations = buildConversations(userId);
          int totalElements = allConversations.size();
          int totalPages = (int) Math.ceil((double) totalElements / size);
          int start = page * size;
          int end = Math.min(start + size, totalElements);
          List<ConversationDTO> pageContent = start >= totalElements ? List.of() : allConversations.subList(start, end);
          return new PagedResponse<>(pageContent, page, size, totalElements, totalPages, page >= totalPages - 1);
     }

     private List<ConversationDTO> buildConversations(Long userId) {
          List<Message> allMessages = messageRepository.findByUserInvolved(userId);
          Map<String, ConversationDTO> conversationMap = new LinkedHashMap<>();

          for (Message msg : allMessages) {
               boolean incoming = msg.getReceiver().getUserId().equals(userId);
               Long otherUserId = incoming ? msg.getSender().getUserId() : msg.getReceiver().getUserId();
               String productKey = msg.getProduct() != null ? msg.getProduct().getProductId().toString() : "null";
               String key = otherUserId + "_" + productKey;

               ConversationDTO current = conversationMap.get(key);
               long unread = current != null ? current.unreadCount() : 0L;
               if (incoming && !msg.isRead()) {
                    unread++;
               }
               if (current == null) {
                    User otherUser = userRepository.findById(otherUserId).orElse(null);
                    conversationMap.put(key, new ConversationDTO(
                            otherUserId,
                            otherUser != null ? otherUser.getUserName() : "Unknown",
                            msg.getProduct() != null ? msg.getProduct().getProductId() : null,
                            msg.getProduct() != null ? msg.getProduct().getProductName() : null,
                            msg.getContent(),
                            msg.getSentAt().toString(),
                            unread
                    ));
               } else {
                    conversationMap.put(key, new ConversationDTO(
                            current.userId(),
                            current.userName(),
                            current.productId(),
                            current.productName(),
                            current.lastMessage(),
                            current.lastMessageTime(),
                            unread
                    ));
               }
          }

          return new ArrayList<>(conversationMap.values());
     }

     @Override
     public long getUnreadCount(Long userId) {
          return messageRepository.countByReceiverUserIdAndIsReadFalse(userId);
     }

     @Override
     public void markAsRead(Long messageId) {
          Message message = messageRepository.findById(messageId)
                  .orElseThrow(() -> new ResourceNotFoundException("Message", "messageId", messageId));
          message.setRead(true);
          messageRepository.save(message);
     }

      private MessageDTO mapToDTO(Message msg) {
           return new MessageDTO(
                   msg.getMessageId(),
                   msg.getSender().getUserId(),
                   msg.getSender().getUserName(),
                   msg.getReceiver().getUserId(),
                   msg.getReceiver().getUserName(),
                   msg.getProduct() != null ? msg.getProduct().getProductId() : null,
                   msg.getContent(),
                   msg.isRead(),
                   msg.getSentAt()
           );
      }
}
