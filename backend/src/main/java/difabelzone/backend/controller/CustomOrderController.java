package difabelzone.backend.controller;

import difabelzone.backend.config.AppConstants;
import difabelzone.backend.dto.request.CreateCustomOrderRequest;
import difabelzone.backend.dto.request.CustomOrderQuoteRequest;
import difabelzone.backend.dto.request.CustomOrderStatusRequest;
import difabelzone.backend.dto.response.CustomOrderDTO;
import difabelzone.backend.dto.response.CustomOrderStatusHistoryDTO;
import difabelzone.backend.dto.response.PagedResponse;
import difabelzone.backend.service.CustomOrderService;
import difabelzone.backend.util.AuthUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@Tag(name = "Custom Order", description = "Personalized batik custom order requests")
public class CustomOrderController {

    private final CustomOrderService customOrderService;
    private final AuthUtil authUtil;

    public CustomOrderController(CustomOrderService customOrderService, AuthUtil authUtil) {
        this.customOrderService = customOrderService;
        this.authUtil = authUtil;
    }

    @Operation(summary = "Create custom order", description = "Submit a personalized batik order request (customer)")
    @PostMapping("/users/custom-orders")
    public ResponseEntity<CustomOrderDTO> createCustomOrder(@Valid @RequestBody CreateCustomOrderRequest request) {
        Long customerId = authUtil.loggedInUserId();
        CustomOrderDTO dto = customOrderService.createCustomOrder(customerId, request);
        return new ResponseEntity<>(dto, HttpStatus.CREATED);
    }

    @Operation(summary = "Get my custom orders", description = "Get the authenticated customer's custom orders")
    @GetMapping("/users/custom-orders")
    public ResponseEntity<List<CustomOrderDTO>> getMyCustomOrders() {
        Long customerId = authUtil.loggedInUserId();
        List<CustomOrderDTO> orders = customOrderService.getUserCustomOrders(customerId);
        return ResponseEntity.ok(orders);
    }

    @Operation(summary = "Get custom order by ID (customer)")
    @GetMapping("/users/custom-orders/{customOrderId}")
    public ResponseEntity<CustomOrderDTO> getMyCustomOrderById(@PathVariable Long customOrderId) {
        CustomOrderDTO dto = customOrderService.getCustomOrderById(customOrderId);
        return ResponseEntity.ok(dto);
    }

    @Operation(summary = "Update custom order", description = "Update a PENDING custom order (owner only)")
    @PutMapping("/users/custom-orders/{customOrderId}")
    public ResponseEntity<CustomOrderDTO> updateCustomOrder(@PathVariable Long customOrderId,
                                                            @Valid @RequestBody CreateCustomOrderRequest request) {
        Long customerId = authUtil.loggedInUserId();
        CustomOrderDTO dto = customOrderService.updateCustomOrder(customOrderId, customerId, request);
        return ResponseEntity.ok(dto);
    }

    @Operation(summary = "Cancel custom order", description = "Cancel an open custom order (owner only)")
    @PutMapping("/users/custom-orders/{customOrderId}/cancel")
    public ResponseEntity<Map<String, String>> cancelCustomOrder(@PathVariable Long customOrderId) {
        Long customerId = authUtil.loggedInUserId();
        customOrderService.cancelCustomOrder(customOrderId, customerId);
        return ResponseEntity.ok(Map.of("message", "Custom order cancelled"));
    }

    @Operation(summary = "Accept quote", description = "Customer accepts the quoted price of a QUOTED custom order")
    @PutMapping("/users/custom-orders/{customOrderId}/accept")
    public ResponseEntity<CustomOrderDTO> acceptQuote(@PathVariable Long customOrderId) {
        Long customerId = authUtil.loggedInUserId();
        CustomOrderDTO dto = customOrderService.acceptQuote(customOrderId, customerId);
        return ResponseEntity.ok(dto);
    }

    @Operation(summary = "Get custom order status history")
    @GetMapping("/users/custom-orders/{customOrderId}/history")
    public ResponseEntity<List<CustomOrderStatusHistoryDTO>> getMyStatusHistory(@PathVariable Long customOrderId) {
        List<CustomOrderStatusHistoryDTO> history = customOrderService.getStatusHistory(customOrderId);
        return ResponseEntity.ok(history);
    }

    @Operation(summary = "Get all custom orders", description = "Admin listing with status filter")
    @GetMapping("/admin/custom-orders")
    public ResponseEntity<PagedResponse<CustomOrderDTO>> getAllCustomOrders(
            @RequestParam(defaultValue = AppConstants.PAGE_NUMBER) int page,
            @RequestParam(defaultValue = AppConstants.PAGE_SIZE) int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortOrder,
            @RequestParam(required = false) String status) {
        PagedResponse<CustomOrderDTO> result = customOrderService.getAllCustomOrders(page, size, sortBy, sortOrder, status);
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "Get custom order by ID (admin)")
    @GetMapping("/admin/custom-orders/{customOrderId}")
    public ResponseEntity<CustomOrderDTO> getCustomOrderById(@PathVariable Long customOrderId) {
        CustomOrderDTO dto = customOrderService.getCustomOrderById(customOrderId);
        return ResponseEntity.ok(dto);
    }

    @Operation(summary = "Quote custom order", description = "Set a price quote for a PENDING custom order (admin/artisan)")
    @PutMapping("/admin/custom-orders/{customOrderId}/quote")
    public ResponseEntity<CustomOrderDTO> quoteCustomOrder(@PathVariable Long customOrderId,
                                                           @Valid @RequestBody CustomOrderQuoteRequest request) {
        CustomOrderDTO dto = customOrderService.quoteCustomOrder(customOrderId, request);
        return ResponseEntity.ok(dto);
    }

    @Operation(summary = "Reject custom order", description = "Reject a PENDING custom order with a reason (admin/artisan)")
    @PutMapping("/admin/custom-orders/{customOrderId}/reject")
    public ResponseEntity<CustomOrderDTO> rejectCustomOrder(@PathVariable Long customOrderId,
                                                            @RequestParam(required = false) String reason) {
        CustomOrderDTO dto = customOrderService.rejectCustomOrder(customOrderId, reason);
        return ResponseEntity.ok(dto);
    }

    @Operation(summary = "Update custom order status", description = "Advance status to IN_PRODUCTION or COMPLETED (admin/artisan)")
    @PutMapping("/admin/custom-orders/{customOrderId}/status")
    public ResponseEntity<CustomOrderDTO> updateCustomOrderStatus(@PathVariable Long customOrderId,
                                                                  @Valid @RequestBody CustomOrderStatusRequest request) {
        CustomOrderDTO dto = customOrderService.updateCustomOrderStatus(customOrderId, request);
        return ResponseEntity.ok(dto);
    }

    @Operation(summary = "Get custom order status history (admin)")
    @GetMapping("/admin/custom-orders/{customOrderId}/history")
    public ResponseEntity<List<CustomOrderStatusHistoryDTO>> getStatusHistory(@PathVariable Long customOrderId) {
        List<CustomOrderStatusHistoryDTO> history = customOrderService.getStatusHistory(customOrderId);
        return ResponseEntity.ok(history);
    }
}
