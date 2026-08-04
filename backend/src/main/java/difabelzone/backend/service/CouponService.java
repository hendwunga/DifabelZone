package difabelzone.backend.service;

import difabelzone.backend.dto.request.ApplyCouponDTO;
import difabelzone.backend.dto.response.CouponAppliedDTO;
import difabelzone.backend.dto.response.CouponDTO;

import java.math.BigDecimal;
import java.util.List;

public interface CouponService {

     CouponDTO createCoupon(CouponDTO couponDTO);

     List<CouponDTO> getAllCoupons();

     CouponDTO getCouponById(Long couponId);

     CouponDTO updateCoupon(Long couponId, CouponDTO couponDTO);

     void deleteCoupon(Long couponId);

     CouponDTO toggleCouponActive(Long couponId);

     CouponAppliedDTO applyCoupon(ApplyCouponDTO applyCouponDTO);
}
