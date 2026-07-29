package difabelzone.backend.service;

import difabelzone.backend.entity.Notification;
import difabelzone.backend.entity.User;
import difabelzone.backend.dto.response.NotificationDTO;
import difabelzone.backend.dto.response.PagedResponse;

import java.util.List;

public interface NotificationService {
     List<NotificationDTO> getUserNotifications(Long userId);
     PagedResponse<NotificationDTO> getUserNotificationsPaginated(Long userId, int page, int size, String sortBy, String sortOrder);
     long getUnreadCount(Long userId);
     void markAsRead(Long notificationId);
     void markAllAsRead(Long userId);
     void sendNotification(User user, String message, Notification.NotificationType type);
     void deleteNotification(Long notificationId);
}
