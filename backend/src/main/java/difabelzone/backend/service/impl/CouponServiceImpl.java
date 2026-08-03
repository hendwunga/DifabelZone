package difabelzone.backend.service.impl;

import difabelzone.backend.dto.request.ApplyCouponDTO;
import difabelzone.backend.dto.response.CouponAppliedDTO;
import difabelzone.backend.dto.response.CouponDTO;
import difabelzone.backend.entity.Coupon;
import difabelzone.backend.exception.APIException;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.repository.CouponRepository;
import difabelzone.backend.service.CouponService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Service
public class CouponServiceImpl implements CouponService {

     private final CouponRepository couponRepository;

     public CouponServiceImpl(CouponRepository couponRepository) {
          this.couponRepository = couponRepository;
     }

     @Override
     public CouponDTO createCoupon(CouponDTO couponDTO) {
          String code = normalizeCode(couponDTO.code());
          if (couponRepository.findByCode(code).isPresent()) {
               throw new APIException("Coupon code already exists: " + code);
          }

          Coupon coupon = new Coupon();
          applyFields(coupon, couponDTO);
          coupon.setCode(code);
          coupon.setActive(true);

          Coupon savedCoupon = couponRepository.save(coupon);
          return toDTO(savedCoupon);
     }

     @Override
     public List<CouponDTO> getAllCoupons() {
          return couponRepository.findAll().stream()
                  .map(this::toDTO)
                  .toList();
     }

     @Override
     public CouponDTO getCouponById(Long couponId) {
          return toDTO(findCoupon(couponId));
     }

     @Override
     public CouponDTO updateCoupon(Long couponId, CouponDTO couponDTO) {
          Coupon coupon = findCoupon(couponId);
          String code = normalizeCode(couponDTO.code());
          couponRepository.findByCode(code).ifPresent(existing -> {
               if (!existing.getCouponId().equals(couponId)) {
                    throw new APIException("Coupon code already exists: " + code);
               }
          });
          applyFields(coupon, couponDTO);
          coupon.setCode(code);
          return toDTO(couponRepository.save(coupon));
     }

     @Override
     public void deleteCoupon(Long couponId) {
          couponRepository.delete(findCoupon(couponId));
     }

     @Override
     public CouponDTO toggleCouponActive(Long couponId) {
          Coupon coupon = findCoupon(couponId);
          coupon.setActive(!coupon.isActive());
          return toDTO(couponRepository.save(coupon));
     }

     @Override
     public CouponAppliedDTO applyCoupon(ApplyCouponDTO applyCouponDTO) {
          Coupon coupon = findValidCoupon(normalizeCode(applyCouponDTO.code()));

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

          return new CouponAppliedDTO(
                  coupon.getCode(),
                  coupon.getDiscountPercent(),
                  discountAmount,
                  finalTotal
          );
     }

     private Coupon findValidCoupon(String code) {
          Coupon coupon = couponRepository.findByCodeAndIsActiveTrue(code)
                  .orElseThrow(() -> new APIException("Invalid or expired coupon code"));
          if (coupon.getExpiresAt() != null && coupon.getExpiresAt().isBefore(LocalDate.now())) {
               throw new APIException("Coupon has expired");
          }
          return coupon;
     }

     private Coupon findCoupon(Long couponId) {
          return couponRepository.findById(couponId)
                  .orElseThrow(() -> new ResourceNotFoundException("Coupon", "couponId", couponId));
     }

     private void applyFields(Coupon coupon, CouponDTO couponDTO) {
          coupon.setDiscountPercent(couponDTO.discountPercent());
          coupon.setMaxDiscount(couponDTO.maxDiscount());
          coupon.setMinPurchase(couponDTO.minPurchase());
          coupon.setExpiresAt(couponDTO.expiresAt() != null ? LocalDate.parse(couponDTO.expiresAt()) : null);
     }

     private String normalizeCode(String code) {
          return code.toUpperCase(Locale.ROOT);
     }

     private CouponDTO toDTO(Coupon coupon) {
          return new CouponDTO(
                  coupon.getCouponId(),
                  coupon.getCode(),
                  coupon.getDiscountPercent(),
                  coupon.getMaxDiscount(),
                  coupon.getMinPurchase(),
                  coupon.getExpiresAt() != null ? coupon.getExpiresAt().toString() : null,
                  coupon.isActive()
          );
     }
}
