package difabelzone.backend.controller;

import difabelzone.backend.exception.APIException;
import difabelzone.backend.entity.Coupon;
import difabelzone.backend.dto.request.ApplyCouponDTO;
import difabelzone.backend.dto.response.CouponDTO;
import difabelzone.backend.repository.CouponRepository;
import difabelzone.backend.service.DashboardService;
import difabelzone.backend.dto.response.DashboardStatsDTO;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

@RestController
@Tag(name = "Dashboard", description = "Admin dashboard stats and coupon management")
public class DashboardController {

     private final DashboardService dashboardService;

     private final CouponRepository couponRepository;

     public DashboardController(DashboardService dashboardService, CouponRepository couponRepository) {
          this.dashboardService = dashboardService;
          this.couponRepository = couponRepository;
     }

     @Operation(summary = "Get dashboard stats", description = "Get aggregated dashboard statistics (Admin only)")
     @GetMapping("/admin/dashboard")
     public ResponseEntity<DashboardStatsDTO> getDashboard() {
          DashboardStatsDTO stats = dashboardService.getDashboardStats();
          return new ResponseEntity<>(stats, HttpStatus.OK);
     }

     @Operation(summary = "Create coupon", description = "Create a new discount coupon (Admin only)")
     @PostMapping("/admin/coupons")
     public ResponseEntity<CouponDTO> createCoupon(@RequestBody CouponDTO couponDTO) {
          CouponDTO createdCoupon = dashboardService.createCoupon(couponDTO);
          return new ResponseEntity<>(createdCoupon, HttpStatus.CREATED);
     }

     @Operation(summary = "Apply coupon", description = "Apply a coupon code to get discount on cart total")
     @PostMapping("/users/coupons/apply")
     public ResponseEntity<Map<String, Object>> applyCoupon(@RequestBody ApplyCouponDTO applyCouponDTO) {
           Coupon coupon = couponRepository.findByCodeAndIsActiveTrue(applyCouponDTO.code())
                  .orElseThrow(() -> new APIException("Invalid or expired coupon code"));

          if (coupon.getExpiresAt().isBefore(LocalDate.now())) {
               throw new APIException("Coupon has expired");
          }

           BigDecimal cartTotal = BigDecimal.valueOf(applyCouponDTO.cartTotal());
          if (cartTotal.compareTo(BigDecimal.valueOf(coupon.getMinPurchase())) < 0) {
               throw new APIException("Minimum purchase amount is " + coupon.getMinPurchase());
          }

          BigDecimal discountAmount = cartTotal
                  .multiply(BigDecimal.valueOf(coupon.getDiscountPercent()))
                  .divide(BigDecimal.valueOf(100));
          if (coupon.getMaxDiscount() != null && discountAmount.compareTo(BigDecimal.valueOf(coupon.getMaxDiscount())) > 0) {
               discountAmount = BigDecimal.valueOf(coupon.getMaxDiscount());
          }

          BigDecimal finalTotal = cartTotal.subtract(discountAmount);

          return new ResponseEntity<>(Map.of(
                  "discountPercent", coupon.getDiscountPercent(),
                  "discountAmount", discountAmount,
                  "finalTotal", finalTotal,
                  "couponCode", coupon.getCode()
          ), HttpStatus.OK);
     }
}
