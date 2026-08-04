package difabelzone.backend.service;

import difabelzone.backend.dto.request.ApplyCouponDTO;
import difabelzone.backend.dto.response.CouponAppliedDTO;
import difabelzone.backend.dto.response.OrderDTO;
import difabelzone.backend.dto.response.OrderItemDTO;
import difabelzone.backend.dto.response.PaymentDTO;
import difabelzone.backend.dto.response.ProductDTO;
import difabelzone.backend.entity.*;
import difabelzone.backend.exception.APIException;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.repository.*;
import difabelzone.backend.service.impl.FlashSalePriceResolver;
import difabelzone.backend.service.impl.OrderServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private CartRepository cartRepository;
    @Mock
    private AddressRepository addressRepository;
    @Mock
    private OrderItemRepository orderItemRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private CartService cartService;
    @Mock
    private ModelMapper modelMapper;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private UserRepository userRepository;
    @Mock
    private EmailService emailService;
    @Mock
    private CouponService couponService;
    @Mock
    private FlashSalePriceResolver flashSalePriceResolver;

    @InjectMocks
    private OrderServiceImpl orderService;

    private User user;
    private Cart cart;
    private Address address;
    private Product product;
    private CartItem cartItem;
    private Payment payment;
    private Order order;
    private OrderItem orderItem;
    private PaymentDTO paymentDTO;
    private ProductDTO productDTO;
    private OrderItemDTO orderItemDTO;
    private OrderDTO orderDTO;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setUserId(1L);
        user.setUserName("testuser");
        user.setEmail("test@example.com");

        address = new Address();
        address.setAddressId(1L);

        product = new Product();
        product.setProductId(1L);
        product.setProductName("Test Product");
        product.setQuantity(10);
        product.setPrice(BigDecimal.valueOf(100));
        product.setSpecialPrice(BigDecimal.valueOf(90));
        product.setDiscount(BigDecimal.valueOf(10));

        cart = new Cart();
        cart.setCartId(1L);
        cart.setUser(user);
        cart.setTotalPrice(BigDecimal.valueOf(180));

        cartItem = new CartItem();
        cartItem.setCartItemId(1L);
        cartItem.setProduct(product);
        cartItem.setCart(cart);
        cartItem.setQuantity(2);
        cartItem.setDiscount(BigDecimal.valueOf(10));
        cartItem.setProductPrice(BigDecimal.valueOf(90));

        cart.setCartItems(List.of(cartItem));
        lenient().when(flashSalePriceResolver.effectivePrice(any(Product.class)))
                .thenReturn(BigDecimal.valueOf(90));

        payment = new Payment("CREDIT_CARD", "pi_123", "succeeded", "Payment successful", "Stripe");
        payment.setPaymentId(1L);

        order = new Order();
        order.setOrderId(1L);
        order.setEmail("test@example.com");
        order.setOrderDate(LocalDate.now());
        order.setTotalAmount(BigDecimal.valueOf(180));
        order.setOrderStatus(OrderStatus.ORDER_ACCEPTED);
        order.setAddress(address);
        order.setPayment(payment);

        orderItem = new OrderItem();
        orderItem.setOrderItemId(1L);
        orderItem.setProduct(product);
        orderItem.setOrder(order);
        orderItem.setQuantity(2);
        orderItem.setDiscount(BigDecimal.valueOf(10));
        orderItem.setOrderedProductPrice(BigDecimal.valueOf(90));

        order.setOrderItems(List.of(orderItem));

        productDTO = new ProductDTO(1L, "Test Product", null, null, 2,
                BigDecimal.valueOf(100), BigDecimal.valueOf(10), BigDecimal.valueOf(90), null, null,
                null, null, null, null, null, null);

        orderItemDTO = new OrderItemDTO(1L, productDTO, 2,
                BigDecimal.valueOf(10), BigDecimal.valueOf(90));

        paymentDTO = new PaymentDTO(1L, "CREDIT_CARD", "pi_123",
                "succeeded", "Payment successful", "Stripe");

        orderDTO = new OrderDTO(1L, "test@example.com", List.of(orderItemDTO),
                LocalDate.now(), paymentDTO, BigDecimal.valueOf(180),
                null, null,
                OrderStatus.ORDER_ACCEPTED, 1L);
    }

    @Test
    void placeOrder_success() {
        String emailId = "test@example.com";
        Long addressId = 1L;

        when(cartRepository.findCartByEmail(emailId)).thenReturn(cart);
        when(addressRepository.findById(addressId)).thenReturn(Optional.of(address));
        when(paymentRepository.save(any(Payment.class))).thenReturn(payment);
        when(orderRepository.save(any(Order.class))).thenReturn(order);
        when(orderItemRepository.saveAll(anyList())).thenReturn(List.of(orderItem));
        when(productRepository.saveAll(anyList())).thenReturn(List.of(product));
        when(cartService.deleteProductFromCart(anyLong(), anyLong())).thenReturn("deleted");
        when(userRepository.findByEmail(emailId)).thenReturn(Optional.of(user));
        doNothing().when(notificationService).sendNotification(any(User.class), anyString(), any(Notification.NotificationType.class));
        when(modelMapper.map(any(Product.class), eq(ProductDTO.class))).thenReturn(productDTO);
        when(modelMapper.map(any(Payment.class), eq(PaymentDTO.class))).thenReturn(paymentDTO);

        OrderDTO result = orderService.placeOrder(emailId, addressId, "CREDIT_CARD",
                "Stripe", "pi_123", "succeeded", "Payment successful", null);

        assertThat(result).isNotNull();
        assertThat(result.orderId()).isEqualTo(1L);
        assertThat(result.email()).isEqualTo(emailId);
        assertThat(result.totalAmount()).isEqualByComparingTo(BigDecimal.valueOf(180));
        assertThat(result.orderStatus()).isEqualTo(OrderStatus.ORDER_ACCEPTED);
        verify(paymentRepository, times(1)).save(any(Payment.class));
        verify(orderRepository, times(1)).save(any(Order.class));
        verify(orderItemRepository, times(1)).saveAll(anyList());
        verify(productRepository, times(1)).saveAll(anyList());
        verify(cartService, times(1)).deleteProductFromCart(anyLong(), anyLong());
        verify(notificationService, times(1)).sendNotification(any(User.class), anyString(), any(Notification.NotificationType.class));
        verify(emailService, times(1)).sendOrderConfirmation(anyString(), anyString(), anyString());
    }

    @Test
    void placeOrder_appliesActiveFlashSalePrice() {
        String emailId = "test@example.com";
        when(flashSalePriceResolver.effectivePrice(product)).thenReturn(BigDecimal.valueOf(80));

        when(cartRepository.findCartByEmail(emailId)).thenReturn(cart);
        when(addressRepository.findById(1L)).thenReturn(Optional.of(address));
        when(paymentRepository.save(any(Payment.class))).thenReturn(payment);
        when(orderRepository.save(any(Order.class))).thenReturn(order);
        when(orderItemRepository.saveAll(anyList())).thenReturn(List.of(orderItem));
        when(productRepository.saveAll(anyList())).thenReturn(List.of(product));
        when(cartService.deleteProductFromCart(anyLong(), anyLong())).thenReturn("deleted");
        when(userRepository.findByEmail(emailId)).thenReturn(Optional.of(user));
        doNothing().when(notificationService).sendNotification(any(User.class), anyString(), any(Notification.NotificationType.class));
        when(modelMapper.map(any(Product.class), eq(ProductDTO.class))).thenReturn(productDTO);
        when(modelMapper.map(any(Payment.class), eq(PaymentDTO.class))).thenReturn(paymentDTO);

        orderService.placeOrder(emailId, 1L, "CREDIT_CARD", "Stripe", "pi_123",
                "succeeded", "Payment successful", null);

        ArgumentCaptor<Order> orderCaptor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(orderCaptor.capture());
        assertThat(orderCaptor.getValue().getTotalAmount()).isEqualByComparingTo(BigDecimal.valueOf(160));
        ArgumentCaptor<List<OrderItem>> itemsCaptor = ArgumentCaptor.forClass(List.class);
        verify(orderItemRepository).saveAll(itemsCaptor.capture());
        assertThat(itemsCaptor.getValue().get(0).getOrderedProductPrice())
                .isEqualByComparingTo(BigDecimal.valueOf(80));
    }

    @Test
    void placeOrder_cartNotFound_throwsException() {
        String emailId = "test@example.com";
        when(cartRepository.findCartByEmail(emailId)).thenReturn(null);

        assertThatThrownBy(() -> orderService.placeOrder(emailId, 1L, "CREDIT_CARD",
                "Stripe", "pi_123", "succeeded", "Payment successful", null))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Cart");
    }

    @Test
    void placeOrder_withCoupon_appliesDiscountToOrder() {
        String emailId = "test@example.com";

        when(cartRepository.findCartByEmail(emailId)).thenReturn(cart);
        when(addressRepository.findById(1L)).thenReturn(Optional.of(address));
        when(couponService.applyCoupon(any(ApplyCouponDTO.class)))
                .thenReturn(new CouponAppliedDTO("DISABEL10", 10.0, BigDecimal.valueOf(18), BigDecimal.valueOf(162)));
        when(paymentRepository.save(any(Payment.class))).thenReturn(payment);
        when(orderRepository.save(any(Order.class))).thenReturn(order);
        when(orderItemRepository.saveAll(anyList())).thenReturn(List.of(orderItem));
        when(productRepository.saveAll(anyList())).thenReturn(List.of(product));
        when(cartService.deleteProductFromCart(anyLong(), anyLong())).thenReturn("deleted");
        when(userRepository.findByEmail(emailId)).thenReturn(Optional.of(user));
        doNothing().when(notificationService).sendNotification(any(User.class), anyString(), any(Notification.NotificationType.class));
        when(modelMapper.map(any(Product.class), eq(ProductDTO.class))).thenReturn(productDTO);
        when(modelMapper.map(any(Payment.class), eq(PaymentDTO.class))).thenReturn(paymentDTO);

        orderService.placeOrder(emailId, 1L, "CREDIT_CARD", "Stripe", "pi_123",
                "succeeded", "Payment successful", "disabel10");

        ArgumentCaptor<Order> orderCaptor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository, times(1)).save(orderCaptor.capture());
        Order savedOrder = orderCaptor.getValue();
        assertThat(savedOrder.getCouponCode()).isEqualTo("DISABEL10");
        assertThat(savedOrder.getCouponDiscount()).isEqualByComparingTo(BigDecimal.valueOf(18));
        assertThat(savedOrder.getTotalAmount()).isEqualByComparingTo(BigDecimal.valueOf(162));
        verify(couponService, times(1)).applyCoupon(any(ApplyCouponDTO.class));
    }

    @Test
    void placeOrder_addressNotFound_throwsException() {
        String emailId = "test@example.com";
        when(cartRepository.findCartByEmail(emailId)).thenReturn(cart);
        when(addressRepository.findById(anyLong())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.placeOrder(emailId, 99L, "CREDIT_CARD",
                "Stripe", "pi_123", "succeeded", "Payment successful", null))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Address");
    }

    @Test
    void placeOrder_insufficientStock_throwsException() {
        String emailId = "test@example.com";
        product.setQuantity(1);

        when(cartRepository.findCartByEmail(emailId)).thenReturn(cart);
        when(addressRepository.findById(1L)).thenReturn(Optional.of(address));
        when(paymentRepository.save(any(Payment.class))).thenReturn(payment);
        when(orderRepository.save(any(Order.class))).thenReturn(order);

        assertThatThrownBy(() -> orderService.placeOrder(emailId, 1L, "CREDIT_CARD",
                "Stripe", "pi_123", "succeeded", "Payment successful", null))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("Insufficient stock");
    }

    @Test
    void getOrdersByUser_returnsOrderList() {
        String emailId = "test@example.com";
        when(orderRepository.findByEmailWithItems(emailId)).thenReturn(List.of(order));
        when(modelMapper.map(any(Product.class), eq(ProductDTO.class))).thenReturn(productDTO);
        when(modelMapper.map(any(Payment.class), eq(PaymentDTO.class))).thenReturn(paymentDTO);

        List<OrderDTO> result = orderService.getOrdersByUser(emailId);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).orderId()).isEqualTo(1L);
        assertThat(result.get(0).email()).isEqualTo(emailId);
        verify(orderRepository, times(1)).findByEmailWithItems(emailId);
    }

    @Test
    void getOrdersByUser_emptyList() {
        String emailId = "test@example.com";
        when(orderRepository.findByEmailWithItems(emailId)).thenReturn(List.of());

        List<OrderDTO> result = orderService.getOrdersByUser(emailId);

        assertThat(result).isEmpty();
        verify(orderRepository, times(1)).findByEmailWithItems(emailId);
        verifyNoInteractions(modelMapper);
    }
}
