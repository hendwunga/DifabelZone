package difabelzone.backend.service;

import difabelzone.backend.dto.response.NotificationDTO;
import difabelzone.backend.entity.Notification;
import difabelzone.backend.entity.User;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.repository.NotificationRepository;
import difabelzone.backend.service.impl.NotificationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private ModelMapper modelMapper;

    @InjectMocks
    private NotificationServiceImpl notificationService;

    private User user;
    private Notification notification;
    private NotificationDTO notificationDTO;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setUserId(1L);
        user.setEmail("test@example.com");

        notification = new Notification();
        notification.setNotificationId(1L);
        notification.setUser(user);
        notification.setMessage("Test notification");
        notification.setType(Notification.NotificationType.ORDER);
        notification.setRead(false);
        notification.setCreatedAt(LocalDateTime.now());

        notificationDTO = new NotificationDTO(
                1L,
                "Test notification",
                "ORDER",
                false,
                notification.getCreatedAt()
        );
    }

    @Test
    void getUserNotifications_returnsList() {
        when(notificationRepository.findByUserUserIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(notification));
        when(modelMapper.map(notification, NotificationDTO.class)).thenReturn(notificationDTO);

        List<NotificationDTO> result = notificationService.getUserNotifications(1L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).message()).isEqualTo("Test notification");
        assertThat(result.get(0).type()).isEqualTo("ORDER");
    }

    @Test
    void getUnreadCount_returnsCount() {
        when(notificationRepository.countByUserUserIdAndIsReadFalse(1L)).thenReturn(3L);

        long result = notificationService.getUnreadCount(1L);

        assertThat(result).isEqualTo(3L);
    }

    @Test
    void markAsRead_success() {
        when(notificationRepository.findById(1L)).thenReturn(Optional.of(notification));
        when(notificationRepository.save(any(Notification.class))).thenReturn(notification);

        notificationService.markAsRead(1L);

        assertThat(notification.isRead()).isTrue();
        verify(notificationRepository, times(1)).save(notification);
    }

    @Test
    void markAsRead_notFound_throwsException() {
        when(notificationRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> notificationService.markAsRead(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Notification");
    }

    @Test
    void markAllAsRead_success() {
        Notification notification2 = new Notification();
        notification2.setNotificationId(2L);
        notification2.setRead(false);

        when(notificationRepository.findByUserUserIdOrderByCreatedAtDesc(1L))
                .thenReturn(List.of(notification, notification2));
        when(notificationRepository.saveAll(anyList())).thenReturn(List.of(notification, notification2));

        notificationService.markAllAsRead(1L);

        assertThat(notification.isRead()).isTrue();
        assertThat(notification2.isRead()).isTrue();
        verify(notificationRepository, times(1)).saveAll(anyList());
    }

    @Test
    void sendNotification_success() {
        when(notificationRepository.save(any(Notification.class))).thenReturn(notification);

        notificationService.sendNotification(user, "Test notification", Notification.NotificationType.ORDER);

        verify(notificationRepository, times(1)).save(any(Notification.class));
    }

    @Test
    void deleteNotification_success() {
        when(notificationRepository.findById(1L)).thenReturn(Optional.of(notification));
        doNothing().when(notificationRepository).delete(notification);

        notificationService.deleteNotification(1L);

        verify(notificationRepository, times(1)).delete(notification);
    }

    @Test
    void deleteNotification_notFound_throwsException() {
        when(notificationRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> notificationService.deleteNotification(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Notification");
    }
}
