package difabelzone.backend.service.impl;


import difabelzone.backend.exception.APIException;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.entity.*;
import difabelzone.backend.dto.response.OrderDTO;
import difabelzone.backend.dto.response.OrderItemDTO;
import difabelzone.backend.dto.response.PagedResponse;
import difabelzone.backend.dto.response.PaymentDTO;
import difabelzone.backend.dto.response.ProductDTO;
import difabelzone.backend.repository.*;
import difabelzone.backend.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import difabelzone.backend.service.OrderService;
import difabelzone.backend.service.CartService;
import difabelzone.backend.service.NotificationService;
import difabelzone.backend.service.EmailService;
import difabelzone.backend.service.CouponService;

@Service
public class OrderServiceImpl implements OrderService {

     private final CartRepository cartRepository;
     private final AddressRepository addressRepository;
     private final OrderItemRepository orderItemRepository;
     private final OrderRepository orderRepository;
     private final PaymentRepository paymentRepository;
       private final CartService cartService;
       private final ModelMapper modelMapper;
       private final ProductRepository productRepository;
        private final NotificationService notificationService;
        private final UserRepository userRepository;
        private final EmailService emailService;
        private final CouponService couponService;
        private final FlashSalePriceResolver flashSalePriceResolver;

       public OrderServiceImpl(CartRepository cartRepository, AddressRepository addressRepository, OrderItemRepository orderItemRepository, OrderRepository orderRepository, PaymentRepository paymentRepository, CartService cartService, ModelMapper modelMapper, ProductRepository productRepository, NotificationService notificationService, UserRepository userRepository, EmailService emailService, CouponService couponService, FlashSalePriceResolver flashSalePriceResolver) {
          this.cartRepository = cartRepository;
          this.addressRepository = addressRepository;
          this.orderItemRepository = orderItemRepository;
          this.orderRepository = orderRepository;
          this.paymentRepository = paymentRepository;
          this.cartService = cartService;
          this.modelMapper = modelMapper;
          this.productRepository = productRepository;
           this.notificationService = notificationService;
           this.userRepository = userRepository;
           this.emailService = emailService;
           this.couponService = couponService;
           this.flashSalePriceResolver = flashSalePriceResolver;
      }

     @Transactional
     @Override
     public OrderDTO placeOrder(String emailId, Long addressId, String paymentMethod, String pgName, String pgPaymentId, String pgStatus, String pgResponseMessage, String couponCode) {
          Cart cart = cartRepository.findCartByEmail(emailId);
          if (cart == null) {
               throw new ResourceNotFoundException("Cart", "email", emailId);
          }

          Address address = addressRepository.findById(addressId)
                  .orElseThrow(() -> new ResourceNotFoundException("Address", "addressId", addressId));

          List<CartItem> cartItems = cart.getCartItems();
          if (cartItems.isEmpty()) {
               throw new APIException("Cart is empty");
          }

          BigDecimal cartTotal = cartItems.stream()
                  .map(item -> flashSalePriceResolver.effectivePrice(item.getProduct())
                          .multiply(BigDecimal.valueOf(item.getQuantity())))
                  .reduce(BigDecimal.ZERO, BigDecimal::add);

          BigDecimal totalAmount = cartTotal;
          BigDecimal couponDiscount = null;
          String appliedCouponCode = null;
          if (couponCode != null && !couponCode.isBlank()) {
               difabelzone.backend.dto.response.CouponAppliedDTO applied = couponService.applyCoupon(
                       new difabelzone.backend.dto.request.ApplyCouponDTO(couponCode, cartTotal.doubleValue()));
               couponDiscount = applied.discountAmount();
               appliedCouponCode = applied.couponCode();
               totalAmount = applied.finalTotal();
          }

          Order order = new Order();
          order.setEmail(emailId);
          order.setOrderDate(LocalDate.now());
          order.setTotalAmount(totalAmount);
          order.setCouponCode(appliedCouponCode);
          order.setCouponDiscount(couponDiscount);
          order.setOrderStatus(isPendingPaymentMethod(paymentMethod)
                  ? OrderStatus.PENDING_PAYMENT
                  : OrderStatus.ORDER_ACCEPTED);
          order.setAddress(address);

          Payment payment = new Payment(paymentMethod, pgPaymentId, pgStatus, pgResponseMessage, pgName);
          payment.setOrder(order);
          payment = paymentRepository.save(payment);
          order.setPayment(payment);

          Order savedOrder = orderRepository.save(order);

          for (CartItem cartItem : cartItems) {
               Product product = cartItem.getProduct();
               Integer stock = product.getQuantity();
               if (stock == null || stock < cartItem.getQuantity()) {
                    throw new APIException("Insufficient stock for " + product.getProductName()
                            + ". Available: " + (stock != null ? stock : 0) + ", Requested: " + cartItem.getQuantity());
               }
          }

          List<OrderItem> orderItems = new ArrayList<>();
          for (CartItem cartItem : cartItems) {
               OrderItem orderItem = new OrderItem();
               orderItem.setProduct(cartItem.getProduct());
               orderItem.setQuantity(cartItem.getQuantity());
               orderItem.setDiscount(cartItem.getDiscount());
               orderItem.setOrderedProductPrice(flashSalePriceResolver.effectivePrice(cartItem.getProduct()));
               orderItem.setOrder(savedOrder);
               orderItems.add(orderItem);
          }

          orderItems = orderItemRepository.saveAll(orderItems);

          List<Product> updatedProducts = cart.getCartItems().stream().map(item -> {
               Product product = item.getProduct();
               product.setQuantity(product.getQuantity() - item.getQuantity());
               cartService.deleteProductFromCart(cart.getCartId(), product.getProductId());
               return product;
          }).toList();
          productRepository.saveAll(updatedProducts);

            List<OrderItemDTO> orderItemDTOS = orderItems.stream()
                    .map(this::toOrderItemDTO)
                    .toList();
           OrderDTO orderDTO = new OrderDTO(
                   savedOrder.getOrderId(),
                   savedOrder.getEmail(),
                   orderItemDTOS,
                   savedOrder.getOrderDate(),
                   modelMapper.map(savedOrder.getPayment(), PaymentDTO.class),
                   savedOrder.getTotalAmount(),
                   savedOrder.getCouponCode(),
                   savedOrder.getCouponDiscount(),
                   savedOrder.getOrderStatus(),
                   addressId
           );

          userRepository.findByEmail(emailId).ifPresent(user -> {
                   notificationService.sendNotification(user,
                           "Order #" + savedOrder.getOrderId() + " has been placed successfully! Total: Rp" + savedOrder.getTotalAmount(),
                           difabelzone.backend.entity.Notification.NotificationType.ORDER);
                   emailService.sendOrderConfirmation(user.getEmail(),
                           String.valueOf(savedOrder.getOrderId()), user.getUserName());
          });

           return orderDTO;
     }

      @Override
      public List<OrderDTO> getOrdersByUser(String emailId) {
           List<Order> orders = orderRepository.findByEmailWithItems(emailId);
           return orders.stream().map(order -> {
                List<OrderItemDTO> items = order.getOrderItems().stream()
                        .map(this::toOrderItemDTO)
                        .toList();
                return new OrderDTO(
                        order.getOrderId(),
                        order.getEmail(),
                        items,
                        order.getOrderDate(),
                        modelMapper.map(order.getPayment(), PaymentDTO.class),
                        order.getTotalAmount(),
                        order.getCouponCode(),
                        order.getCouponDiscount(),
                        order.getOrderStatus(),
                        order.getAddress() != null ? order.getAddress().getAddressId() : null
                );
           }).toList();
      }

      @Override
      public PagedResponse<OrderDTO> getOrdersByUserPaginated(String emailId, int page, int size, String sortBy, String sortOrder) {
           Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.fromString(sortOrder), sortBy));
           Page<Order> orderPage = orderRepository.findByEmailPaginated(emailId, pageable);
           List<OrderDTO> content = orderPage.getContent().stream().map(order -> {
                List<OrderItemDTO> items = order.getOrderItems().stream()
                        .map(this::toOrderItemDTO)
                        .toList();
                return new OrderDTO(
                        order.getOrderId(),
                        order.getEmail(),
                        items,
                        order.getOrderDate(),
                        modelMapper.map(order.getPayment(), PaymentDTO.class),
                        order.getTotalAmount(),
                        order.getCouponCode(),
                        order.getCouponDiscount(),
                        order.getOrderStatus(),
                        order.getAddress() != null ? order.getAddress().getAddressId() : null
                );
           }).toList();
           return new PagedResponse<>(content, orderPage.getNumber(), orderPage.getSize(),
                   orderPage.getTotalElements(), orderPage.getTotalPages(), orderPage.isLast());
      }

      private OrderItemDTO toOrderItemDTO(OrderItem item) {
           ProductDTO productDTO = modelMapper.map(item.getProduct(), ProductDTO.class);
           return new OrderItemDTO(
                   item.getOrderItemId(),
                   productDTO,
                   item.getQuantity(),
                   item.getDiscount(),
                   item.getOrderedProductPrice()
           );
      }

      private boolean isPendingPaymentMethod(String paymentMethod) {
           if (paymentMethod == null) {
                return false;
           }
           return "MIDTRANS".equalsIgnoreCase(paymentMethod)
                   || "SNAP".equalsIgnoreCase(paymentMethod)
                   || "BANK_TRANSFER".equalsIgnoreCase(paymentMethod)
                   || "MANUAL".equalsIgnoreCase(paymentMethod)
                   || "TRANSFER".equalsIgnoreCase(paymentMethod)
                   || "VIRTUAL_ACCOUNT".equalsIgnoreCase(paymentMethod);
      }
 }
