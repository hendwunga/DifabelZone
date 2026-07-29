package difabelzone.backend.service.impl;

import difabelzone.backend.exception.APIException;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.entity.FlashSale;
import difabelzone.backend.entity.Product;
import difabelzone.backend.dto.response.FlashSaleDTO;
import difabelzone.backend.repository.FlashSaleRepository;
import difabelzone.backend.repository.ProductRepository;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import difabelzone.backend.service.FlashSaleService;

@Service
public class FlashSaleServiceImpl implements FlashSaleService {

     private final FlashSaleRepository flashSaleRepository;
     private final ProductRepository productRepository;
     private final ModelMapper modelMapper;

     public FlashSaleServiceImpl(FlashSaleRepository flashSaleRepository, ProductRepository productRepository, ModelMapper modelMapper) {
          this.flashSaleRepository = flashSaleRepository;
          this.productRepository = productRepository;
          this.modelMapper = modelMapper;
     }

     @Override
     public FlashSaleDTO createFlashSale(FlashSaleDTO flashSaleDTO) {
           Product product = productRepository.findById(flashSaleDTO.productId())
                   .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", flashSaleDTO.productId()));

           if (flashSaleDTO.startsAt().isAfter(flashSaleDTO.endsAt())) {
                throw new APIException("Start time must be before end time");
           }

           if (flashSaleDTO.startsAt().isBefore(LocalDateTime.now())) {
                throw new APIException("Start time must be in the future");
           }

           List<FlashSale> existingSales = flashSaleRepository
                   .findByIsActiveTrueAndStartsAtBeforeAndEndsAtAfter(flashSaleDTO.endsAt(), flashSaleDTO.startsAt());
           boolean hasOverlap = existingSales.stream()
                   .anyMatch(fs -> fs.getProduct().getProductId().equals(flashSaleDTO.productId()));
          if (hasOverlap) {
               throw new APIException("This product already has a flash sale scheduled for the overlapping time period");
          }

          FlashSale flashSale = new FlashSale();
           flashSale.setTitle(flashSaleDTO.title());
           flashSale.setDiscountPercent(flashSaleDTO.discountPercent());
           flashSale.setStartsAt(flashSaleDTO.startsAt());
           flashSale.setEndsAt(flashSaleDTO.endsAt());
          flashSale.setActive(true);
          flashSale.setProduct(product);

          FlashSale saved = flashSaleRepository.save(flashSale);
           return new FlashSaleDTO(
                   saved.getFlashSaleId(),
                   saved.getTitle(),
                   saved.getDiscountPercent(),
                   saved.getStartsAt(),
                   saved.getEndsAt(),
                   saved.isActive(),
                   product.getProductId(),
                   product.getProductName()
           );
     }

     @Override
     public List<FlashSaleDTO> getActiveFlashSales() {
          LocalDateTime now = LocalDateTime.now();
          List<FlashSale> sales = flashSaleRepository.findByIsActiveTrueAndStartsAtBeforeAndEndsAtAfter(now, now);
           return sales.stream().map(s -> new FlashSaleDTO(
                   s.getFlashSaleId(),
                   s.getTitle(),
                   s.getDiscountPercent(),
                   s.getStartsAt(),
                   s.getEndsAt(),
                   s.isActive(),
                   s.getProduct().getProductId(),
                   s.getProduct().getProductName()
           )).toList();
     }

     @Override
     public void deleteFlashSale(Long flashSaleId) {
          FlashSale flashSale = flashSaleRepository.findById(flashSaleId)
                  .orElseThrow(() -> new ResourceNotFoundException("FlashSale", "flashSaleId", flashSaleId));
          flashSaleRepository.delete(flashSale);
     }
}
