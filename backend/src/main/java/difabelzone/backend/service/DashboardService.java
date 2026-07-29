package difabelzone.backend.service;

import difabelzone.backend.dto.response.CouponDTO;
import difabelzone.backend.dto.response.DashboardStatsDTO;

public interface DashboardService {
     DashboardStatsDTO getDashboardStats();
     CouponDTO createCoupon(CouponDTO couponDTO);
}
