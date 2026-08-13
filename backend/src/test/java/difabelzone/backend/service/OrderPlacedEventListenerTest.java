package difabelzone.backend.service;

import difabelzone.backend.entity.Notification;
import difabelzone.backend.entity.Order;
import difabelzone.backend.entity.User;
import difabelzone.backend.event.OrderPlacedEvent;
import difabelzone.backend.event.OrderPlacedEventListener;
import difabelzone.backend.repository.OrderRepository;
import difabelzone.backend.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderPlacedEventListenerTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private EmailService emailService;

    private OrderPlacedEventListener listener;

    @BeforeEach
    void setUp() {
        listener = new OrderPlacedEventListener(orderRepository, userRepository, notificationService, emailService);
    }

    @Test
    void onOrderPlaced_sendsNotificationAndEmail() {
        Order order = new Order();
        order.setOrderId(1L);
        order.setEmail("test@example.com");
        order.setTotalAmount(BigDecimal.valueOf(180));

        User user = new User();
        user.setUserId(1L);
        user.setUserName("testuser");
        user.setEmail("test@example.com");

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));

        listener.onOrderPlaced(new OrderPlacedEvent(1L, "test@example.com"));

        verify(notificationService, times(1)).sendNotification(user,
                "Order #1 has been placed successfully! Total: Rp180", Notification.NotificationType.ORDER);
        verify(emailService, times(1)).sendOrderConfirmation("test@example.com", "1", "testuser");
    }

    @Test
    void onOrderPlaced_orderMissing_doesNothing() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        listener.onOrderPlaced(new OrderPlacedEvent(99L, "test@example.com"));

        verifyNoInteractions(notificationService, emailService, userRepository);
    }
}
