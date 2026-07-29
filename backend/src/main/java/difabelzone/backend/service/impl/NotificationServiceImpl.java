package difabelzone.backend.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import difabelzone.backend.config.WebSocketSessionManager;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.entity.Notification;
import difabelzone.backend.entity.User;
import difabelzone.backend.dto.response.NotificationDTO;
import difabelzone.backend.dto.response.PagedResponse;
import difabelzone.backend.repository.NotificationRepository;
import org.modelmapper.ModelMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import difabelzone.backend.service.NotificationService;

@Service
public class NotificationServiceImpl implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationServiceImpl.class);
     private final NotificationRepository notificationRepository;
     private final ModelMapper modelMapper;
     private final WebSocketSessionManager sessionManager;
     private final ObjectMapper objectMapper;

     public NotificationServiceImpl(NotificationRepository notificationRepository, ModelMapper modelMapper,
                                    WebSocketSessionManager sessionManager, ObjectMapper objectMapper) {
          this.notificationRepository = notificationRepository;
          this.modelMapper = modelMapper;
          this.sessionManager = sessionManager;
          this.objectMapper = objectMapper;
     }

     @Override
     public List<NotificationDTO> getUserNotifications(Long userId) {
          List<Notification> notifications = notificationRepository.findByUserUserIdOrderByCreatedAtDesc(userId);
           return notifications.stream()
                   .map(n -> {
                        NotificationDTO dto = modelMapper.map(n, NotificationDTO.class);
                        return new NotificationDTO(dto.notificationId(), dto.message(), n.getType().name(), dto.isRead(), dto.createdAt());
                   })
                   .toList();
     }

     @Override
     public PagedResponse<NotificationDTO> getUserNotificationsPaginated(Long userId, int page, int size, String sortBy, String sortOrder) {
          Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.fromString(sortOrder), sortBy));
          Page<Notification> notificationPage = notificationRepository.findByUserUserIdOrderByCreatedAtDesc(userId, pageable);
          List<NotificationDTO> content = notificationPage.getContent().stream()
                  .map(n -> {
                       NotificationDTO dto = modelMapper.map(n, NotificationDTO.class);
                       return new NotificationDTO(dto.notificationId(), dto.message(), n.getType().name(), dto.isRead(), dto.createdAt());
                  })
                  .toList();
          return new PagedResponse<>(content, notificationPage.getNumber(), notificationPage.getSize(),
                  notificationPage.getTotalElements(), notificationPage.getTotalPages(), notificationPage.isLast());
     }

     @Override
     public long getUnreadCount(Long userId) {
          return notificationRepository.countByUserUserIdAndIsReadFalse(userId);
     }

     @Override
     public void markAsRead(Long notificationId) {
          Notification notification = notificationRepository.findById(notificationId)
                  .orElseThrow(() -> new ResourceNotFoundException("Notification", "notificationId", notificationId));
          notification.setRead(true);
          notificationRepository.save(notification);
     }

     @Override
     public void markAllAsRead(Long userId) {
          List<Notification> notifications = notificationRepository.findByUserUserIdOrderByCreatedAtDesc(userId);
          notifications.forEach(n -> n.setRead(true));
          notificationRepository.saveAll(notifications);
     }

     @Override
     public void sendNotification(User user, String message, Notification.NotificationType type) {
          Notification notification = new Notification();
          notification.setUser(user);
          notification.setMessage(message);
          notification.setType(type);
          notification.setRead(false);
          notificationRepository.save(notification);

          try {
               String json = objectMapper.writeValueAsString(Map.of(
                       "type", "NOTIFICATION",
                       "notificationId", notification.getNotificationId(),
                       "message", notification.getMessage(),
                       "notificationType", notification.getType().name(),
                       "isRead", notification.isRead(),
                       "createdAt", notification.getCreatedAt() != null ? notification.getCreatedAt().toString() : ""
               ));
               sessionManager.sendToUser(user.getUserId(), json);
          } catch (Exception e) {
               log.warn("Failed to push notification via WS", e);
          }
     }

     @Override
     public void deleteNotification(Long notificationId) {
          Notification notification = notificationRepository.findById(notificationId)
                  .orElseThrow(() -> new ResourceNotFoundException("Notification", "notificationId", notificationId));
          notificationRepository.delete(notification);
     }
}
