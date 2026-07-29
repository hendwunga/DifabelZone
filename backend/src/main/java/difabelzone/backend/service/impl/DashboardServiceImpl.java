package difabelzone.backend.service.impl;

import difabelzone.backend.entity.*;
import difabelzone.backend.dto.response.*;
import difabelzone.backend.repository.*;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;
import difabelzone.backend.service.DashboardService;

@Service
public class DashboardServiceImpl implements DashboardService {

     private final UserRepository userRepository;
     private final ProductRepository productRepository;
     private final OrderRepository orderRepository;
     private final CategoryRepository categoryRepository;
     private final OrderItemRepository orderItemRepository;
     private final NotificationRepository notificationRepository;
     private final CouponRepository couponRepository;
     private final ModelMapper modelMapper;

     public DashboardServiceImpl(UserRepository userRepository, ProductRepository productRepository, OrderRepository orderRepository, CategoryRepository categoryRepository, OrderItemRepository orderItemRepository, NotificationRepository notificationRepository, CouponRepository couponRepository, ModelMapper modelMapper) {
          this.userRepository = userRepository;
          this.productRepository = productRepository;
          this.orderRepository = orderRepository;
          this.categoryRepository = categoryRepository;
          this.orderItemRepository = orderItemRepository;
          this.notificationRepository = notificationRepository;
          this.couponRepository = couponRepository;
          this.modelMapper = modelMapper;
     }

      @Override
      public DashboardStatsDTO getDashboardStats() {
           BigDecimal revenue = orderRepository.calculateTotalRevenue();
           long unread = notificationRepository.countAllUnread();

           List<TopProductDTO> topProducts = orderItemRepository.findTopSellingProducts(PageRequest.of(0, 5));

           List<Order> recentOrders = orderRepository.findTop5ByOrderByOrderIdDesc();
           List<OrderDTO> recentOrderDTOs = recentOrders.stream().map(order -> {
                List<OrderItemDTO> items = order.getOrderItems().stream()
                        .map(item -> modelMapper.map(item, OrderItemDTO.class))
                        .toList();
                return new OrderDTO(
                        order.getOrderId(),
                        order.getEmail(),
                        items,
                        order.getOrderDate(),
                        modelMapper.map(order.getPayment(), PaymentDTO.class),
                        order.getTotalAmount(),
                        order.getOrderStatus(),
                        order.getAddress() != null ? order.getAddress().getAddressId() : null
                );
           }).toList();

           return new DashboardStatsDTO(
                   userRepository.count(),
                   productRepository.count(),
                   orderRepository.count(),
                   revenue != null ? revenue : BigDecimal.ZERO,
                   categoryRepository.count(),
                   unread,
                   topProducts,
                   recentOrderDTOs
           );
      }

      @Override
      public CouponDTO createCoupon(CouponDTO couponDTO) {
           Coupon coupon = new Coupon();
           coupon.setCode(couponDTO.code());
           coupon.setDiscountPercent(couponDTO.discountPercent());
           coupon.setMaxDiscount(couponDTO.maxDiscount());
           coupon.setMinPurchase(couponDTO.minPurchase());
           coupon.setExpiresAt(java.time.LocalDate.parse(couponDTO.expiresAt()));
           coupon.setActive(true);

           Coupon savedCoupon = couponRepository.save(coupon);
           return new CouponDTO(
                   savedCoupon.getCouponId(),
                   savedCoupon.getCode(),
                   savedCoupon.getDiscountPercent(),
                   savedCoupon.getMaxDiscount(),
                   savedCoupon.getMinPurchase(),
                   savedCoupon.getExpiresAt().toString(),
                   savedCoupon.isActive()
           );
      }
}
