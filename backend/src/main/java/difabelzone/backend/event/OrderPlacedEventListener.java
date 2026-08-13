package difabelzone.backend.event;

import difabelzone.backend.entity.Notification;
import difabelzone.backend.entity.Order;
import difabelzone.backend.repository.OrderRepository;
import difabelzone.backend.repository.UserRepository;
import difabelzone.backend.service.EmailService;
import difabelzone.backend.service.NotificationService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class OrderPlacedEventListener {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final EmailService emailService;

    public OrderPlacedEventListener(OrderRepository orderRepository, UserRepository userRepository,
                                    NotificationService notificationService, EmailService emailService) {
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.emailService = emailService;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderPlaced(OrderPlacedEvent event) {
        Order order = orderRepository.findById(event.orderId()).orElse(null);
        if (order == null) {
            return;
        }
        userRepository.findByEmail(event.email()).ifPresent(user -> {
            notificationService.sendNotification(user,
                    "Order #" + order.getOrderId() + " has been placed successfully! Total: Rp" + order.getTotalAmount(),
                    Notification.NotificationType.ORDER);
            emailService.sendOrderConfirmation(user.getEmail(), String.valueOf(order.getOrderId()), user.getUserName());
        });
    }
}
