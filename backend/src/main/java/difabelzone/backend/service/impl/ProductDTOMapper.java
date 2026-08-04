package difabelzone.backend.service.impl;

import difabelzone.backend.dto.response.AccessibilityAttributeDTO;
import difabelzone.backend.dto.response.ProductDTO;
import difabelzone.backend.entity.Product;
import difabelzone.backend.service.ReviewService;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ProductDTOMapper {

     private final ModelMapper modelMapper;
     private final ReviewService reviewService;
     private final FlashSalePriceResolver flashSalePriceResolver;

     @Value("${spring.application.image.base.url}")
     private String imageBaseUrl;

     public ProductDTOMapper(ModelMapper modelMapper, ReviewService reviewService,
                             FlashSalePriceResolver flashSalePriceResolver) {
          this.modelMapper = modelMapper;
          this.reviewService = reviewService;
          this.flashSalePriceResolver = flashSalePriceResolver;
     }

     public ProductDTO toDTO(Product product) {
          ProductDTO dto = modelMapper.map(product, ProductDTO.class);
          String imageName = product.getImage();
          dto.setImage(imageBaseUrl.endsWith("/") ? imageBaseUrl + imageName : imageBaseUrl + "/" + imageName);
          dto.setAccessibilityAttributes(
                  product.getAccessibilityAttributes().stream()
                          .map(attr -> modelMapper.map(attr, AccessibilityAttributeDTO.class))
                          .toList()
          );
          dto.setAverageAccessibilityScore(reviewService.getAverageAccessibilityScore(product.getProductId()));
          dto.setAverageRating(reviewService.getAverageRating(product.getProductId()));
          dto.setFlashSalePrice(flashSalePriceResolver.activeFlashPrice(product.getProductId()).orElse(null));
          if (product.getUser() != null) {
               dto.setSellerId(product.getUser().getUserId());
               dto.setSellerName(product.getUser().getUserName());
               dto.setSellerIsDisabilityOwned(product.getUser().getIsDisabilityOwned());
               dto.setSellerDisabilityDescription(product.getUser().getDisabilityDescription());
          }
          return dto;
     }
}
