package difabelzone.backend.controller;

import difabelzone.backend.dto.request.ApplyCouponDTO;
import difabelzone.backend.dto.response.CouponAppliedDTO;
import difabelzone.backend.dto.response.CouponDTO;
import difabelzone.backend.service.CouponService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Tag(name = "Coupon", description = "Discount coupon management (admin) and application (user)")
public class CouponController {

     private final CouponService couponService;

     public CouponController(CouponService couponService) {
          this.couponService = couponService;
     }

     @Operation(summary = "Create coupon", description = "Create a new discount coupon (Admin only)")
     @PostMapping("/admin/coupons")
     public ResponseEntity<CouponDTO> createCoupon(@Valid @RequestBody CouponDTO couponDTO) {
          return new ResponseEntity<>(couponService.createCoupon(couponDTO), HttpStatus.CREATED);
     }

     @Operation(summary = "Get all coupons", description = "List all discount coupons (Admin only)")
     @GetMapping("/admin/coupons")
     public ResponseEntity<List<CouponDTO>> getAllCoupons() {
          return ResponseEntity.ok(couponService.getAllCoupons());
     }

     @Operation(summary = "Get coupon by ID", description = "Get a single coupon by its ID (Admin only)")
     @GetMapping("/admin/coupons/{couponId}")
     public ResponseEntity<CouponDTO> getCouponById(@PathVariable Long couponId) {
          return ResponseEntity.ok(couponService.getCouponById(couponId));
     }

     @Operation(summary = "Update coupon", description = "Update coupon details (Admin only)")
     @PutMapping("/admin/coupons/{couponId}")
     public ResponseEntity<CouponDTO> updateCoupon(@PathVariable Long couponId, @Valid @RequestBody CouponDTO couponDTO) {
          return ResponseEntity.ok(couponService.updateCoupon(couponId, couponDTO));
     }

     @Operation(summary = "Delete coupon", description = "Delete a coupon (Admin only)")
     @DeleteMapping("/admin/coupons/{couponId}")
     public ResponseEntity<Void> deleteCoupon(@PathVariable Long couponId) {
          couponService.deleteCoupon(couponId);
          return ResponseEntity.noContent().build();
     }

     @Operation(summary = "Toggle coupon active status", description = "Activate/deactivate a coupon (Admin only)")
     @PatchMapping("/admin/coupons/{couponId}/toggle")
     public ResponseEntity<CouponDTO> toggleCoupon(@PathVariable Long couponId) {
          return ResponseEntity.ok(couponService.toggleCouponActive(couponId));
     }

     @Operation(summary = "Apply coupon", description = "Validate a coupon code and calculate the discount for a cart total")
     @PostMapping("/users/coupons/apply")
     public ResponseEntity<CouponAppliedDTO> applyCoupon(@RequestBody ApplyCouponDTO applyCouponDTO) {
          return ResponseEntity.ok(couponService.applyCoupon(applyCouponDTO));
     }
}
