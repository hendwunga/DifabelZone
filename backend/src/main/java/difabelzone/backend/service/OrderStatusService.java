package difabelzone.backend.service;

import difabelzone.backend.dto.response.OrderStatusDTO;

import java.util.List;

public interface OrderStatusService {
     OrderStatusDTO updateOrderStatus(Long orderId, String status, String note);
     List<OrderStatusDTO> getOrderStatusHistory(Long orderId);
}
