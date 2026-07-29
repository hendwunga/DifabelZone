package difabelzone.backend.service.impl;

import difabelzone.backend.exception.APIException;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.entity.Order;
import difabelzone.backend.entity.OrderStatus;
import difabelzone.backend.entity.OrderStatusHistory;
import difabelzone.backend.dto.response.OrderStatusDTO;
import difabelzone.backend.repository.OrderRepository;
import difabelzone.backend.repository.OrderStatusHistoryRepository;
import difabelzone.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import difabelzone.backend.service.OrderStatusService;
import difabelzone.backend.service.NotificationService;

@Service
public class OrderStatusServiceImpl implements OrderStatusService {

     private final OrderStatusHistoryRepository historyRepository;
     private final OrderRepository orderRepository;
     private final NotificationService notificationService;
     private final UserRepository userRepository;

     public OrderStatusServiceImpl(OrderStatusHistoryRepository historyRepository, OrderRepository orderRepository, NotificationService notificationService, UserRepository userRepository) {
          this.historyRepository = historyRepository;
          this.orderRepository = orderRepository;
          this.notificationService = notificationService;
          this.userRepository = userRepository;
     }

     @Override
     public OrderStatusDTO updateOrderStatus(Long orderId, String status, String note) {
          OrderStatus orderStatus;
          try {
               orderStatus = OrderStatus.fromDisplayName(status);
          } catch (IllegalArgumentException e) {
               throw new APIException(e.getMessage());
          }

          Order order = orderRepository.findById(orderId)
                  .orElseThrow(() -> new ResourceNotFoundException("Order", "orderId", orderId));

          order.setOrderStatus(orderStatus);
          orderRepository.save(order);

          OrderStatusHistory history = new OrderStatusHistory();
          history.setOrder(order);
          history.setStatus(orderStatus);
          history.setNote(note);
          historyRepository.save(history);

          userRepository.findByEmail(order.getEmail()).ifPresent(user ->
                  notificationService.sendNotification(user,
                          "Order #" + orderId + " status updated to: " + orderStatus.getDisplayName(),
                          difabelzone.backend.entity.Notification.NotificationType.ORDER));

          return new OrderStatusDTO(history.getId(), orderStatus, note, history.getCreatedAt());
     }

     @Override
     public List<OrderStatusDTO> getOrderStatusHistory(Long orderId) {
          orderRepository.findById(orderId)
                  .orElseThrow(() -> new ResourceNotFoundException("Order", "orderId", orderId));

          return historyRepository.findByOrderOrderIdOrderByCreatedAtDesc(orderId).stream()
                  .map(h -> new OrderStatusDTO(h.getId(), h.getStatus(), h.getNote(), h.getCreatedAt()))
                  .toList();
     }
}
