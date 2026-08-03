package difabelzone.backend.service;

import difabelzone.backend.dto.request.CreateCustomOrderRequest;
import difabelzone.backend.dto.request.CustomOrderQuoteRequest;
import difabelzone.backend.dto.request.CustomOrderStatusRequest;
import difabelzone.backend.dto.response.CustomOrderDTO;
import difabelzone.backend.dto.response.CustomOrderStatusHistoryDTO;
import difabelzone.backend.dto.response.PagedResponse;

import java.util.List;

public interface CustomOrderService {
    CustomOrderDTO createCustomOrder(Long customerId, CreateCustomOrderRequest request);
    PagedResponse<CustomOrderDTO> getAllCustomOrders(int page, int size, String sortBy, String sortOrder, String status);
    CustomOrderDTO getCustomOrderById(Long customOrderId);
    List<CustomOrderDTO> getUserCustomOrders(Long customerId);
    CustomOrderDTO updateCustomOrder(Long customOrderId, Long customerId, CreateCustomOrderRequest request);
    void cancelCustomOrder(Long customOrderId, Long customerId);
    CustomOrderDTO acceptQuote(Long customOrderId, Long customerId);
    CustomOrderDTO quoteCustomOrder(Long customOrderId, CustomOrderQuoteRequest request);
    CustomOrderDTO rejectCustomOrder(Long customOrderId, String reason);
    CustomOrderDTO updateCustomOrderStatus(Long customOrderId, CustomOrderStatusRequest request);
    List<CustomOrderStatusHistoryDTO> getStatusHistory(Long customOrderId);
}
