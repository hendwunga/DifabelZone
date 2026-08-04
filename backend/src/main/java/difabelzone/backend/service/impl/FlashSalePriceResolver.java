package difabelzone.backend.service.impl;

import difabelzone.backend.entity.FlashSale;
import difabelzone.backend.entity.Product;
import difabelzone.backend.repository.FlashSaleRepository;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Component
public class FlashSalePriceResolver {

     private static final int SCALE = 2;

     private final FlashSaleRepository flashSaleRepository;

     public FlashSalePriceResolver(FlashSaleRepository flashSaleRepository) {
          this.flashSaleRepository = flashSaleRepository;
     }

     public Optional<BigDecimal> activeFlashPrice(Long productId) {
          return activeFlashPricesFor(List.of(productId)).getOrDefault(productId, Optional.empty());
     }

     public Map<Long, Optional<BigDecimal>> activeFlashPricesFor(Collection<Long> productIds) {
          Map<Long, Optional<BigDecimal>> result = new HashMap<>();
          if (productIds == null || productIds.isEmpty()) {
               return result;
          }
          Set<Long> ids = new HashSet<>(productIds);
          LocalDateTime now = LocalDateTime.now();
          List<FlashSale> active = flashSaleRepository
                  .findByIsActiveTrueAndStartsAtBeforeAndEndsAtAfter(now, now);
          for (FlashSale flashSale : active) {
               if (flashSale.getProduct() == null) {
                    continue;
               }
               Long productId = flashSale.getProduct().getProductId();
               if (ids.contains(productId)) {
                    BigDecimal base = flashSale.getProduct().getSpecialPrice();
                    result.put(productId, Optional.of(
                            flashPrice(base != null ? base : BigDecimal.ZERO, flashSale.getDiscountPercent())));
               }
          }
          for (Long id : ids) {
               result.putIfAbsent(id, Optional.empty());
          }
          return result;
     }

     public BigDecimal effectivePrice(Product product) {
          if (product == null) {
               return BigDecimal.ZERO;
          }
          BigDecimal base = product.getSpecialPrice() != null ? product.getSpecialPrice() : BigDecimal.ZERO;
          return activeFlashPrice(product.getProductId()).orElse(base);
     }

     public BigDecimal flashPrice(BigDecimal base, double percent) {
          if (base == null) {
               base = BigDecimal.ZERO;
          }
          BigDecimal factor = BigDecimal.ONE.subtract(
                  BigDecimal.valueOf(percent).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
          return base.multiply(factor).setScale(SCALE, RoundingMode.HALF_UP);
     }
}
