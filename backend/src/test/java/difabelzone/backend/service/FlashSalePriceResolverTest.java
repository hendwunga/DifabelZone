package difabelzone.backend.service;

import difabelzone.backend.entity.FlashSale;
import difabelzone.backend.entity.Product;
import difabelzone.backend.repository.FlashSaleRepository;
import difabelzone.backend.service.impl.FlashSalePriceResolver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FlashSalePriceResolverTest {

    @Mock private FlashSaleRepository flashSaleRepository;

    @InjectMocks
    private FlashSalePriceResolver resolver;

    private Product product(Long id, BigDecimal specialPrice) {
        Product p = new Product();
        p.setProductId(id);
        p.setSpecialPrice(specialPrice);
        return p;
    }

    private FlashSale activeSale(Product product, double percent) {
        FlashSale sale = new FlashSale();
        sale.setProduct(product);
        sale.setDiscountPercent(percent);
        sale.setActive(true);
        return sale;
    }

    @Test
    void activeFlashPrice_returnsDiscountPrice() {
        Product p = product(1L, BigDecimal.valueOf(300000));
        when(flashSaleRepository.findByIsActiveTrueAndStartsAtBeforeAndEndsAtAfter(any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of(activeSale(p, 20)));

        Optional<BigDecimal> price = resolver.activeFlashPrice(1L);

        assertThat(price).isPresent();
        assertThat(price.get()).isEqualByComparingTo(BigDecimal.valueOf(240000));
    }

    @Test
    void activeFlashPrice_noActiveSale_returnsEmpty() {
        when(flashSaleRepository.findByIsActiveTrueAndStartsAtBeforeAndEndsAtAfter(any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of());

        assertThat(resolver.activeFlashPrice(1L)).isEmpty();
    }

    @Test
    void activeFlashPricesFor_batchesByProduct() {
        Product p1 = product(1L, BigDecimal.valueOf(300000));
        Product p2 = product(2L, BigDecimal.valueOf(200000));
        when(flashSaleRepository.findByIsActiveTrueAndStartsAtBeforeAndEndsAtAfter(any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of(activeSale(p1, 20), activeSale(p2, 50)));

        Map<Long, Optional<BigDecimal>> result = resolver.activeFlashPricesFor(List.of(1L, 2L));

        assertThat(result.get(1L).orElse(null)).isEqualByComparingTo(BigDecimal.valueOf(240000));
        assertThat(result.get(2L).orElse(null)).isEqualByComparingTo(BigDecimal.valueOf(100000));
    }

    @Test
    void effectivePrice_usesFlashPriceWhenActive() {
        Product p = product(1L, BigDecimal.valueOf(300000));
        when(flashSaleRepository.findByIsActiveTrueAndStartsAtBeforeAndEndsAtAfter(any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of(activeSale(p, 10)));

        assertThat(resolver.effectivePrice(p)).isEqualByComparingTo(BigDecimal.valueOf(270000));
    }

    @Test
    void effectivePrice_fallsBackToSpecialPrice() {
        Product p = product(1L, BigDecimal.valueOf(300000));
        when(flashSaleRepository.findByIsActiveTrueAndStartsAtBeforeAndEndsAtAfter(any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of());

        assertThat(resolver.effectivePrice(p)).isEqualByComparingTo(BigDecimal.valueOf(300000));
    }

    @Test
    void flashPrice_computesPercentOff() {
        assertThat(resolver.flashPrice(BigDecimal.valueOf(100000), 25.0))
                .isEqualByComparingTo(BigDecimal.valueOf(75000));
        assertThat(resolver.flashPrice(BigDecimal.valueOf(99000), 33.0))
                .isEqualByComparingTo(BigDecimal.valueOf(66330));
    }
}
