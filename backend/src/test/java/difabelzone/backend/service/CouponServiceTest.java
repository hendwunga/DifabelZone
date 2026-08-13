package difabelzone.backend.service;

import difabelzone.backend.dto.request.ApplyCouponDTO;
import difabelzone.backend.dto.response.CouponAppliedDTO;
import difabelzone.backend.dto.response.CouponDTO;
import difabelzone.backend.entity.Coupon;
import difabelzone.backend.exception.APIException;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.repository.CouponRepository;
import difabelzone.backend.service.impl.CouponServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CouponServiceTest {

    @Mock
    private CouponRepository couponRepository;

    @InjectMocks
    private CouponServiceImpl couponService;

    private Coupon coupon;
    private CouponDTO couponDTO;

    @BeforeEach
    void setUp() {
        coupon = new Coupon();
        coupon.setCouponId(1L);
        coupon.setCode("DISABEL10");
        coupon.setDiscountPercent(10.0);
        coupon.setMaxDiscount(50000.0);
        coupon.setMinPurchase(100000.0);
        coupon.setExpiresAt(LocalDate.now().plusDays(30));
        coupon.setActive(true);

        couponDTO = new CouponDTO(1L, "DISABEL10", 10.0, 50000.0, 100000.0,
                LocalDate.now().plusDays(30).toString(), true);
    }

    @Test
    void createCoupon_success_upperCasesCodeAndActivates() {
        when(couponRepository.findByCode("WELCOME5")).thenReturn(Optional.empty());
        when(couponRepository.save(any(Coupon.class))).thenAnswer(inv -> {
            Coupon c = inv.getArgument(0);
            c.setCouponId(1L);
            return c;
        });

        CouponDTO dto = new CouponDTO(null, "welcome5", 5.0, null, 0.0,
                null, false);
        CouponDTO result = couponService.createCoupon(dto);

        assertThat(result.code()).isEqualTo("WELCOME5");
        assertThat(result.isActive()).isTrue();
        verify(couponRepository, times(1)).save(any(Coupon.class));
    }

    @Test
    void createCoupon_duplicateCode_throwsException() {
        when(couponRepository.findByCode("DISABEL10")).thenReturn(Optional.of(coupon));

        assertThatThrownBy(() -> couponService.createCoupon(couponDTO))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void getAllCoupons_returnsAll() {
        when(couponRepository.findAll()).thenReturn(List.of(coupon));

        List<CouponDTO> result = couponService.getAllCoupons();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).code()).isEqualTo("DISABEL10");
    }

    @Test
    void getCouponById_success() {
        when(couponRepository.findById(1L)).thenReturn(Optional.of(coupon));

        CouponDTO result = couponService.getCouponById(1L);

        assertThat(result.couponId()).isEqualTo(1L);
        assertThat(result.discountPercent()).isEqualTo(10.0);
    }

    @Test
    void getCouponById_notFound_throwsException() {
        when(couponRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> couponService.getCouponById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Coupon");
    }

    @Test
    void updateCoupon_success() {
        when(couponRepository.findById(1L)).thenReturn(Optional.of(coupon));
        when(couponRepository.findByCode("NEWCODE")).thenReturn(Optional.empty());
        when(couponRepository.save(any(Coupon.class))).thenAnswer(inv -> inv.getArgument(0));

        CouponDTO updated = new CouponDTO(1L, "NEWCODE", 20.0, 100000.0, 50000.0,
                LocalDate.now().plusDays(10).toString(), true);
        CouponDTO result = couponService.updateCoupon(1L, updated);

        assertThat(result.code()).isEqualTo("NEWCODE");
        assertThat(result.discountPercent()).isEqualTo(20.0);
        verify(couponRepository, times(1)).save(coupon);
    }

    @Test
    void updateCoupon_codeTakenByAnother_throwsException() {
        when(couponRepository.findById(1L)).thenReturn(Optional.of(coupon));
        Coupon other = new Coupon();
        other.setCouponId(2L);
        other.setCode("OTHER");
        when(couponRepository.findByCode("OTHER")).thenReturn(Optional.of(other));

        CouponDTO updated = new CouponDTO(1L, "OTHER", 10.0, null, 0.0, null, true);

        assertThatThrownBy(() -> couponService.updateCoupon(1L, updated))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void toggleCouponActive_flipsStatus() {
        when(couponRepository.findById(1L)).thenReturn(Optional.of(coupon));
        when(couponRepository.save(any(Coupon.class))).thenAnswer(inv -> inv.getArgument(0));

        CouponDTO result = couponService.toggleCouponActive(1L);

        assertThat(result.isActive()).isFalse();
    }

    @Test
    void deleteCoupon_success() {
        when(couponRepository.findById(1L)).thenReturn(Optional.of(coupon));

        couponService.deleteCoupon(1L);

        verify(couponRepository, times(1)).delete(coupon);
    }

    @Test
    void applyCoupon_success_calculatesDiscount() {
        when(couponRepository.findByCodeAndIsActiveTrue("DISABEL10")).thenReturn(Optional.of(coupon));

        CouponAppliedDTO result = couponService.applyCoupon(new ApplyCouponDTO("DISABEL10", BigDecimal.valueOf(250000)));

        assertThat(result.discountAmount()).isEqualByComparingTo(BigDecimal.valueOf(25000));
        assertThat(result.finalTotal()).isEqualByComparingTo(BigDecimal.valueOf(225000));
    }

    @Test
    void applyCoupon_success_codeIsCaseInsensitive() {
        when(couponRepository.findByCodeAndIsActiveTrue("DISABEL10")).thenReturn(Optional.of(coupon));

        CouponAppliedDTO result = couponService.applyCoupon(new ApplyCouponDTO("disabel10", BigDecimal.valueOf(250000)));

        assertThat(result.couponCode()).isEqualTo("DISABEL10");
        assertThat(result.finalTotal()).isEqualByComparingTo(BigDecimal.valueOf(225000));
    }

    @Test
    void applyCoupon_discountCappedByMaxDiscount() {
        when(couponRepository.findByCodeAndIsActiveTrue("DISABEL10")).thenReturn(Optional.of(coupon));

        CouponAppliedDTO result = couponService.applyCoupon(new ApplyCouponDTO("DISABEL10", BigDecimal.valueOf(1000000)));

        assertThat(result.discountAmount()).isEqualByComparingTo(BigDecimal.valueOf(50000));
        assertThat(result.finalTotal()).isEqualByComparingTo(BigDecimal.valueOf(950000));
    }

    @Test
    void applyCoupon_invalidCode_throwsException() {
        when(couponRepository.findByCodeAndIsActiveTrue("INVALID")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> couponService.applyCoupon(new ApplyCouponDTO("INVALID", BigDecimal.valueOf(250000))))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("Invalid or expired coupon code");
    }

    @Test
    void applyCoupon_expired_throwsException() {
        coupon.setExpiresAt(LocalDate.now().minusDays(1));
        when(couponRepository.findByCodeAndIsActiveTrue("DISABEL10")).thenReturn(Optional.of(coupon));

        assertThatThrownBy(() -> couponService.applyCoupon(new ApplyCouponDTO("DISABEL10", BigDecimal.valueOf(250000))))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("expired");
    }

    @Test
    void applyCoupon_belowMinPurchase_throwsException() {
        when(couponRepository.findByCodeAndIsActiveTrue("DISABEL10")).thenReturn(Optional.of(coupon));

        assertThatThrownBy(() -> couponService.applyCoupon(new ApplyCouponDTO("DISABEL10", BigDecimal.valueOf(50000))))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("Minimum purchase amount");
    }
}
