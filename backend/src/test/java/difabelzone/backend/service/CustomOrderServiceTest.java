package difabelzone.backend.service;

import difabelzone.backend.dto.request.CreateCustomOrderRequest;
import difabelzone.backend.dto.request.CustomOrderQuoteRequest;
import difabelzone.backend.dto.request.CustomOrderStatusRequest;
import difabelzone.backend.dto.response.CustomOrderDTO;
import difabelzone.backend.dto.response.PagedResponse;
import difabelzone.backend.entity.*;
import difabelzone.backend.exception.APIException;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.repository.CustomOrderRepository;
import difabelzone.backend.repository.CustomOrderStatusHistoryRepository;
import difabelzone.backend.repository.ProductRepository;
import difabelzone.backend.repository.UserRepository;
import difabelzone.backend.service.impl.CustomOrderServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomOrderServiceTest {

    @Mock
    private CustomOrderRepository customOrderRepository;

    @Mock
    private CustomOrderStatusHistoryRepository statusHistoryRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private CustomOrderServiceImpl customOrderService;

    private User customer;
    private Product product;
    private CustomOrder customOrder;
    private CreateCustomOrderRequest createRequest;
    private CreateCustomOrderRequest updateRequest;

    @BeforeEach
    void setUp() {
        customer = new User();
        customer.setUserId(1L);
        customer.setUserName("testuser");
        customer.setEmail("test@example.com");

        product = new Product();
        product.setProductId(10L);
        product.setProductName("Batik Parang Sogan");

        customOrder = new CustomOrder();
        customOrder.setCustomOrderId(1L);
        customOrder.setCustomer(customer);
        customOrder.setProduct(product);
        customOrder.setTitle("Custom Batik Kebaya");
        customOrder.setDescription("I want a kebaya with parang rusak motif in dark blue and gold");
        customOrder.setSize("M");
        customOrder.setQuantity(1);
        customOrder.setBudgetMax(BigDecimal.valueOf(1500000));
        customOrder.setStatus(CustomOrderStatus.PENDING);
        customOrder.setCreatedAt(LocalDateTime.now());

        createRequest = new CreateCustomOrderRequest(
                10L,
                "Custom Batik Kebaya",
                "I want a kebaya with parang rusak motif in dark blue and gold",
                "M",
                1,
                BigDecimal.valueOf(1500000),
                null,
                null);

        updateRequest = new CreateCustomOrderRequest(
                10L,
                "Updated Kebaya",
                "I updated the design to use sogan motif instead",
                "L",
                2,
                BigDecimal.valueOf(2000000),
                null,
                null);
    }

    @Test
    void createCustomOrder_success() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        when(customOrderRepository.save(any(CustomOrder.class))).thenAnswer(invocation -> {
            CustomOrder c = invocation.getArgument(0);
            c.setCustomOrderId(1L);
            c.setCreatedAt(LocalDateTime.now());
            return c;
        });
        when(statusHistoryRepository.findByCustomOrderCustomOrderIdOrderByCreatedAtAsc(anyLong()))
                .thenReturn(List.of());

        CustomOrderDTO result = customOrderService.createCustomOrder(1L, createRequest);

        assertThat(result).isNotNull();
        assertThat(result.customOrderId()).isEqualTo(1L);
        assertThat(result.title()).isEqualTo("Custom Batik Kebaya");
        assertThat(result.productName()).isEqualTo("Batik Parang Sogan");
        assertThat(result.status()).isEqualTo("PENDING");
        verify(statusHistoryRepository, times(1)).save(any(CustomOrderStatusHistory.class));
    }

    @Test
    void createCustomOrder_userNotFound_throwsException() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customOrderService.createCustomOrder(99L, createRequest))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("User");
    }

    @Test
    void createCustomOrder_productNotFound_throwsException() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        CreateCustomOrderRequest badRequest = new CreateCustomOrderRequest(
                99L, "Title", "A valid description long enough here", "M", 1,
                BigDecimal.valueOf(1500000), null, null);

        assertThatThrownBy(() -> customOrderService.createCustomOrder(1L, badRequest))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Product");
    }

    @Test
    void getCustomOrderById_success() {
        when(customOrderRepository.findById(1L)).thenReturn(Optional.of(customOrder));
        when(statusHistoryRepository.findByCustomOrderCustomOrderIdOrderByCreatedAtAsc(1L))
                .thenReturn(List.of());

        CustomOrderDTO result = customOrderService.getCustomOrderById(1L);

        assertThat(result).isNotNull();
        assertThat(result.customOrderId()).isEqualTo(1L);
    }

    @Test
    void getCustomOrderById_notFound_throwsException() {
        when(customOrderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customOrderService.getCustomOrderById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("CustomOrder");
    }

    @Test
    void getUserCustomOrders_returnsList() {
        when(customOrderRepository.findByCustomerUserId(1L)).thenReturn(List.of(customOrder));
        when(statusHistoryRepository.findByCustomOrderCustomOrderIdOrderByCreatedAtAsc(1L))
                .thenReturn(List.of());

        List<CustomOrderDTO> result = customOrderService.getUserCustomOrders(1L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).customerName()).isEqualTo("testuser");
    }

    @Test
    void getAllCustomOrders_returnsPagedResponse() {
        Page<CustomOrder> orderPage = new PageImpl<>(
                List.of(customOrder), PageRequest.of(0, 10), 1);
        when(customOrderRepository.findAll(any(Pageable.class))).thenReturn(orderPage);
        when(statusHistoryRepository.findByCustomOrderCustomOrderIdOrderByCreatedAtAsc(1L))
                .thenReturn(List.of());

        PagedResponse<CustomOrderDTO> result = customOrderService.getAllCustomOrders(0, 10, "createdAt", "desc", null);

        assertThat(result).isNotNull();
        assertThat(result.content()).hasSize(1);
        assertThat(result.totalElements()).isEqualTo(1);
    }

    @Test
    void updateCustomOrder_success() {
        when(customOrderRepository.findById(1L)).thenReturn(Optional.of(customOrder));
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        when(customOrderRepository.save(any(CustomOrder.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(statusHistoryRepository.findByCustomOrderCustomOrderIdOrderByCreatedAtAsc(1L))
                .thenReturn(List.of());

        CustomOrderDTO result = customOrderService.updateCustomOrder(1L, 1L, updateRequest);

        assertThat(result.title()).isEqualTo("Updated Kebaya");
        assertThat(result.size()).isEqualTo("L");
        assertThat(result.quantity()).isEqualTo(2);
    }

    @Test
    void updateCustomOrder_notOwner_throwsException() {
        when(customOrderRepository.findById(1L)).thenReturn(Optional.of(customOrder));

        assertThatThrownBy(() -> customOrderService.updateCustomOrder(1L, 2L, updateRequest))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("your own");
    }

    @Test
    void updateCustomOrder_notPending_throwsException() {
        customOrder.setStatus(CustomOrderStatus.QUOTED);
        when(customOrderRepository.findById(1L)).thenReturn(Optional.of(customOrder));

        assertThatThrownBy(() -> customOrderService.updateCustomOrder(1L, 1L, updateRequest))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("PENDING");
    }

    @Test
    void cancelCustomOrder_success() {
        when(customOrderRepository.findById(1L)).thenReturn(Optional.of(customOrder));
        when(customOrderRepository.save(any(CustomOrder.class))).thenAnswer(invocation -> invocation.getArgument(0));

        customOrderService.cancelCustomOrder(1L, 1L);

        assertThat(customOrder.getStatus()).isEqualTo(CustomOrderStatus.CANCELLED);
        verify(statusHistoryRepository, times(1)).save(any(CustomOrderStatusHistory.class));
    }

    @Test
    void cancelCustomOrder_notOwner_throwsException() {
        when(customOrderRepository.findById(1L)).thenReturn(Optional.of(customOrder));

        assertThatThrownBy(() -> customOrderService.cancelCustomOrder(1L, 2L))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("your own");
    }

    @Test
    void quoteCustomOrder_success() {
        when(customOrderRepository.findById(1L)).thenReturn(Optional.of(customOrder));
        when(customOrderRepository.save(any(CustomOrder.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(statusHistoryRepository.findByCustomOrderCustomOrderIdOrderByCreatedAtAsc(1L))
                .thenReturn(List.of());
        doNothing().when(notificationService).sendNotification(any(), any(), any());

        CustomOrderQuoteRequest quoteRequest = new CustomOrderQuoteRequest(
                BigDecimal.valueOf(1200000), "Included batik tulis process");

        CustomOrderDTO result = customOrderService.quoteCustomOrder(1L, quoteRequest);

        assertThat(result.status()).isEqualTo("QUOTED");
        assertThat(result.quotedPrice()).isEqualByComparingTo(BigDecimal.valueOf(1200000));
        verify(notificationService, times(1)).sendNotification(any(), any(), any());
    }

    @Test
    void quoteCustomOrder_notPending_throwsException() {
        customOrder.setStatus(CustomOrderStatus.QUOTED);
        when(customOrderRepository.findById(1L)).thenReturn(Optional.of(customOrder));

        CustomOrderQuoteRequest quoteRequest = new CustomOrderQuoteRequest(
                BigDecimal.valueOf(1200000), null);

        assertThatThrownBy(() -> customOrderService.quoteCustomOrder(1L, quoteRequest))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("PENDING");
    }

    @Test
    void acceptQuote_success() {
        customOrder.setStatus(CustomOrderStatus.QUOTED);
        customOrder.setQuotedPrice(BigDecimal.valueOf(1200000));
        when(customOrderRepository.findById(1L)).thenReturn(Optional.of(customOrder));
        when(customOrderRepository.save(any(CustomOrder.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(statusHistoryRepository.findByCustomOrderCustomOrderIdOrderByCreatedAtAsc(1L))
                .thenReturn(List.of());

        CustomOrderDTO result = customOrderService.acceptQuote(1L, 1L);

        assertThat(result.status()).isEqualTo("ACCEPTED");
    }

    @Test
    void acceptQuote_notQuoted_throwsException() {
        when(customOrderRepository.findById(1L)).thenReturn(Optional.of(customOrder));

        assertThatThrownBy(() -> customOrderService.acceptQuote(1L, 1L))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("QUOTED");
    }

    @Test
    void acceptQuote_notOwner_throwsException() {
        customOrder.setStatus(CustomOrderStatus.QUOTED);
        when(customOrderRepository.findById(1L)).thenReturn(Optional.of(customOrder));

        assertThatThrownBy(() -> customOrderService.acceptQuote(1L, 2L))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("your own");
    }

    @Test
    void rejectCustomOrder_success() {
        when(customOrderRepository.findById(1L)).thenReturn(Optional.of(customOrder));
        when(customOrderRepository.save(any(CustomOrder.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(statusHistoryRepository.findByCustomOrderCustomOrderIdOrderByCreatedAtAsc(1L))
                .thenReturn(List.of());
        doNothing().when(notificationService).sendNotification(any(), any(), any());

        CustomOrderDTO result = customOrderService.rejectCustomOrder(1L, "Material not available");

        assertThat(result.status()).isEqualTo("REJECTED");
        verify(notificationService, times(1)).sendNotification(any(), any(), any());
    }

    @Test
    void updateCustomOrderStatus_toProduction_success() {
        customOrder.setStatus(CustomOrderStatus.ACCEPTED);
        when(customOrderRepository.findById(1L)).thenReturn(Optional.of(customOrder));
        when(customOrderRepository.save(any(CustomOrder.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(statusHistoryRepository.findByCustomOrderCustomOrderIdOrderByCreatedAtAsc(1L))
                .thenReturn(List.of());
        doNothing().when(notificationService).sendNotification(any(), any(), any());

        CustomOrderStatusRequest request = new CustomOrderStatusRequest("IN_PRODUCTION", "Starting production");

        CustomOrderDTO result = customOrderService.updateCustomOrderStatus(1L, request);

        assertThat(result.status()).isEqualTo("IN_PRODUCTION");
    }

    @Test
    void updateCustomOrderStatus_invalidTransition_throwsException() {
        customOrder.setStatus(CustomOrderStatus.PENDING);
        when(customOrderRepository.findById(1L)).thenReturn(Optional.of(customOrder));

        CustomOrderStatusRequest request = new CustomOrderStatusRequest("IN_PRODUCTION", null);

        assertThatThrownBy(() -> customOrderService.updateCustomOrderStatus(1L, request))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("ACCEPTED");
    }

    @Test
    void getStatusHistory_returnsHistory() {
        when(customOrderRepository.findById(1L)).thenReturn(Optional.of(customOrder));

        CustomOrderStatusHistory h1 = new CustomOrderStatusHistory();
        h1.setId(1L);
        h1.setStatus(CustomOrderStatus.PENDING);
        h1.setNote("Custom order submitted");
        h1.setCreatedAt(LocalDateTime.now());

        when(statusHistoryRepository.findByCustomOrderCustomOrderIdOrderByCreatedAtAsc(1L))
                .thenReturn(List.of(h1));

        var result = customOrderService.getStatusHistory(1L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).status()).isEqualTo("PENDING");
    }
}
