package difabelzone.backend.controller;

import difabelzone.backend.dto.response.OrderStatusDTO;
import difabelzone.backend.service.OrderStatusService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Tag(name = "Order Status", description = "Order status tracking and updates")
public class OrderStatusController {

     private final OrderStatusService orderStatusService;

     public OrderStatusController(OrderStatusService orderStatusService) {
          this.orderStatusService = orderStatusService;
     }

     @Operation(summary = "Update order status", description = "Update the status of an order (Admin only)")
     @PutMapping("/admin/orders/{orderId}/status")
     public ResponseEntity<OrderStatusDTO> updateOrderStatus(@PathVariable Long orderId,
                                                             @RequestParam String status,
                                                             @RequestParam(required = false) String note) {
          OrderStatusDTO updated = orderStatusService.updateOrderStatus(orderId, status, note);
          return new ResponseEntity<>(updated, HttpStatus.OK);
     }

     @Operation(summary = "Get order status history", description = "Get status change history for an order")
     @GetMapping("/users/orders/{orderId}/status")
     public ResponseEntity<List<OrderStatusDTO>> getOrderStatusHistory(@PathVariable Long orderId) {
          List<OrderStatusDTO> history = orderStatusService.getOrderStatusHistory(orderId);
          return new ResponseEntity<>(history, HttpStatus.OK);
     }
}
