package difabelzone.backend.service;

import difabelzone.backend.dto.response.OrderDTO;
import difabelzone.backend.dto.response.PagedResponse;
import jakarta.transaction.Transactional;

import java.util.List;

public interface OrderService {
     @Transactional
     OrderDTO placeOrder(String emailId, Long addressId, String paymentMethod, String pgName, String pgPaymentId, String pgStatus, String pgResponseMessage, String couponCode);

     List<OrderDTO> getOrdersByUser(String emailId);

     PagedResponse<OrderDTO> getOrdersByUserPaginated(String emailId, int page, int size, String sortBy, String sortOrder);
}
