package difabelzone.backend.controller;

import difabelzone.backend.config.AppConstants;
import difabelzone.backend.dto.request.OrderRequestDTO;
import difabelzone.backend.dto.response.OrderDTO;
import difabelzone.backend.dto.response.PagedResponse;
import difabelzone.backend.service.OrderService;
import difabelzone.backend.util.AuthUtil;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "Order", description = "Order placement and history")
public class OrderController {

     private final OrderService orderService;
     private final AuthUtil authUtil;

     public OrderController(OrderService orderService, AuthUtil authUtil) {
          this.orderService = orderService;
          this.authUtil = authUtil;
     }

     @Operation(summary = "Place an order", description = "Create a new order with the specified payment method")
     @PostMapping("/users/orders/payments/{paymentMethod}")
     public ResponseEntity<OrderDTO> orderProducts(@PathVariable String paymentMethod, @RequestBody OrderRequestDTO orderRequestDTO) {
          String emailId = authUtil.loggedInEmail();
           OrderDTO order = orderService.placeOrder(
                   emailId,
                   orderRequestDTO.addressId(),
                   paymentMethod,
                   orderRequestDTO.pgName(),
                   orderRequestDTO.pgPaymentId(),
                   orderRequestDTO.pgStatus(),
                   orderRequestDTO.pgResponseMessage(),
                   orderRequestDTO.couponCode()
           );
          return new ResponseEntity<>(order, HttpStatus.CREATED);
     }

     @Operation(summary = "Get my orders", description = "Get paginated orders for the authenticated user")
     @GetMapping("/users/orders")
     public ResponseEntity<PagedResponse<OrderDTO>> getMyOrders(
             @RequestParam(defaultValue = AppConstants.PAGE_NUMBER) int page,
             @RequestParam(defaultValue = AppConstants.PAGE_SIZE) int size,
             @RequestParam(defaultValue = "orderId") String sortBy,
             @RequestParam(defaultValue = AppConstants.SORT_DIR) String sortOrder) {
          String emailId = authUtil.loggedInEmail();
          PagedResponse<OrderDTO> result = orderService.getOrdersByUserPaginated(emailId, page, size, sortBy, sortOrder);
          return ResponseEntity.ok(result);
     }
}
