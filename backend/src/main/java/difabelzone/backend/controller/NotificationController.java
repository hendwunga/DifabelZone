package difabelzone.backend.controller;

import difabelzone.backend.config.AppConstants;
import difabelzone.backend.dto.response.NotificationDTO;
import difabelzone.backend.dto.response.PagedResponse;
import difabelzone.backend.service.NotificationService;
import difabelzone.backend.util.AuthUtil;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@Tag(name = "Notification", description = "User notifications management")
public class NotificationController {

     private final NotificationService notificationService;

     private final AuthUtil authUtil;

     public NotificationController(NotificationService notificationService, AuthUtil authUtil) {
          this.notificationService = notificationService;
          this.authUtil = authUtil;
     }

     @Operation(summary = "Get notifications", description = "Get paginated notifications for the authenticated user")
     @GetMapping("/users/notifications")
     public ResponseEntity<PagedResponse<NotificationDTO>> getNotifications(
             @RequestParam(defaultValue = AppConstants.PAGE_NUMBER) int page,
             @RequestParam(defaultValue = AppConstants.PAGE_SIZE) int size,
             @RequestParam(defaultValue = "createdAt") String sortBy,
             @RequestParam(defaultValue = AppConstants.SORT_DIR) String sortOrder) {
          Long userId = authUtil.loggedInUserId();
          PagedResponse<NotificationDTO> result = notificationService.getUserNotificationsPaginated(userId, page, size, sortBy, sortOrder);
          return ResponseEntity.ok(result);
     }

     @Operation(summary = "Get unread notification count")
     @GetMapping("/users/notifications/unread-count")
     public ResponseEntity<Map<String, Long>> getUnreadCount() {
          Long userId = authUtil.loggedInUserId();
          long count = notificationService.getUnreadCount(userId);
          return new ResponseEntity<>(Map.of("unreadCount", count), HttpStatus.OK);
     }

     @Operation(summary = "Mark notification as read")
     @PutMapping("/users/notifications/{notificationId}/read")
     public ResponseEntity<Map<String, String>> markAsRead(@PathVariable Long notificationId) {
          notificationService.markAsRead(notificationId);
          return new ResponseEntity<>(Map.of("message", "Notification marked as read"), HttpStatus.OK);
     }

     @Operation(summary = "Mark all notifications as read")
     @PutMapping("/users/notifications/read-all")
     public ResponseEntity<Map<String, String>> markAllAsRead() {
          Long userId = authUtil.loggedInUserId();
          notificationService.markAllAsRead(userId);
          return new ResponseEntity<>(Map.of("message", "All notifications marked as read"), HttpStatus.OK);
     }

     @Operation(summary = "Delete notification")
     @DeleteMapping("/users/notifications/{notificationId}")
     public ResponseEntity<Map<String, String>> deleteNotification(@PathVariable Long notificationId) {
          notificationService.deleteNotification(notificationId);
          return new ResponseEntity<>(Map.of("message", "Notification deleted"), HttpStatus.OK);
     }
}
