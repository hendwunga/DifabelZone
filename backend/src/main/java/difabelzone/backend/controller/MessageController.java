package difabelzone.backend.controller;

import difabelzone.backend.config.AppConstants;
import difabelzone.backend.dto.response.ConversationDTO;
import difabelzone.backend.dto.response.MessageDTO;
import difabelzone.backend.dto.response.PagedResponse;
import difabelzone.backend.service.MessageService;
import difabelzone.backend.util.AuthUtil;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@Tag(name = "Message", description = "Messaging between users")
public class MessageController {

     private final MessageService messageService;

     private final AuthUtil authUtil;

     public MessageController(MessageService messageService, AuthUtil authUtil) {
          this.messageService = messageService;
          this.authUtil = authUtil;
     }

     @Operation(summary = "Send message", description = "Send a message to another user, optionally related to a product")
     @PostMapping("/users/messages")
     public ResponseEntity<MessageDTO> sendMessage(@RequestParam Long receiverId,
                                                   @RequestParam(required = false) Long productId,
                                                   @RequestBody Map<String, String> body) {
          Long senderId = authUtil.loggedInUserId();
          MessageDTO message = messageService.sendMessage(senderId, receiverId, productId, body.get("content"));
          return new ResponseEntity<>(message, HttpStatus.CREATED);
     }

     @Operation(summary = "Get conversation", description = "Get messages between authenticated user and another user")
     @GetMapping("/users/messages/conversation")
     public ResponseEntity<List<MessageDTO>> getConversation(@RequestParam Long otherUserId,
                                                             @RequestParam(required = false) Long productId) {
          Long myId = authUtil.loggedInUserId();
          List<MessageDTO> messages = messageService.getConversation(myId, otherUserId, productId);
          return new ResponseEntity<>(messages, HttpStatus.OK);
     }

     @Operation(summary = "Get all conversations", description = "Get paginated list of conversations for the authenticated user")
     @GetMapping("/users/messages")
     public ResponseEntity<PagedResponse<ConversationDTO>> getConversations(
             @RequestParam(defaultValue = AppConstants.PAGE_NUMBER) int page,
             @RequestParam(defaultValue = AppConstants.PAGE_SIZE) int size,
             @RequestParam(defaultValue = "sentAt") String sortBy,
             @RequestParam(defaultValue = "desc") String sortOrder) {
          Long userId = authUtil.loggedInUserId();
          PagedResponse<ConversationDTO> result = messageService.getConversationsPaginated(userId, page, size, sortBy, sortOrder);
          return ResponseEntity.ok(result);
     }

     @Operation(summary = "Get unread message count")
     @GetMapping("/users/messages/unread-count")
     public ResponseEntity<Map<String, Long>> getUnreadCount() {
          Long userId = authUtil.loggedInUserId();
          long count = messageService.getUnreadCount(userId);
          return new ResponseEntity<>(Map.of("unreadCount", count), HttpStatus.OK);
     }

     @Operation(summary = "Mark message as read")
     @PutMapping("/users/messages/{messageId}/read")
     public ResponseEntity<Map<String, String>> markAsRead(@PathVariable Long messageId) {
          messageService.markAsRead(messageId);
          return new ResponseEntity<>(Map.of("message", "Message marked as read"), HttpStatus.OK);
     }
}
