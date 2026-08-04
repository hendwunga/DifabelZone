package difabelzone.backend.service.impl;

import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.dto.response.AccessibilityAttributeDTO;
import difabelzone.backend.dto.response.ProductDTO;
import difabelzone.backend.entity.Product;
import difabelzone.backend.entity.User;
import difabelzone.backend.entity.Wishlist;
import difabelzone.backend.repository.ProductRepository;
import difabelzone.backend.repository.UserRepository;
import difabelzone.backend.repository.WishlistRepository;
import difabelzone.backend.service.ReviewService;
import difabelzone.backend.service.WishlistService;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class WishlistServiceImpl implements WishlistService {

     private final WishlistRepository wishlistRepository;
     private final UserRepository userRepository;
     private final ProductRepository productRepository;
     private final ModelMapper modelMapper;
     private final ReviewService reviewService;

     @Value("${spring.application.image.base.url}")
     private String imageBaseUrl;

     public WishlistServiceImpl(WishlistRepository wishlistRepository, UserRepository userRepository,
                                ProductRepository productRepository, ModelMapper modelMapper,
                                ReviewService reviewService) {
          this.wishlistRepository = wishlistRepository;
          this.userRepository = userRepository;
          this.productRepository = productRepository;
          this.modelMapper = modelMapper;
          this.reviewService = reviewService;
     }

     @Override
     public List<Long> getWishlistProductIds(Long userId) {
          return wishlistRepository.findByUserUserId(userId)
                  .map(wishlist -> wishlist.getProducts().stream()
                          .map(Product::getProductId)
                          .toList())
                  .orElse(List.of());
     }

     @Override
     public List<ProductDTO> getWishlistProducts(Long userId) {
          return wishlistRepository.findByUserUserId(userId)
                  .map(wishlist -> wishlist.getProducts().stream()
                          .map(this::toProductDTO)
                          .toList())
                  .orElse(List.of());
     }

     @Override
     public void addToWishlist(Long userId, Long productId) {
          User user = userRepository.findById(userId)
                  .orElseThrow(() -> new ResourceNotFoundException("User", "userId", userId));

          Product product = productRepository.findById(productId)
                  .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));

          Wishlist wishlist = wishlistRepository.findByUserUserId(userId)
                  .orElse(new Wishlist());

          if (wishlist.getUser() == null) {
               wishlist.setUser(user);
          }

          if (!wishlist.getProducts().contains(product)) {
               wishlist.getProducts().add(product);
               wishlistRepository.save(wishlist);
          }
     }

     @Override
     public void removeFromWishlist(Long userId, Long productId) {
          Wishlist wishlist = wishlistRepository.findByUserUserId(userId)
                  .orElseThrow(() -> new ResourceNotFoundException("Wishlist", "userId", userId));

          wishlist.getProducts().removeIf(p -> p.getProductId().equals(productId));
          wishlistRepository.save(wishlist);
     }

     @Override
     public boolean isInWishlist(Long userId, Long productId) {
          return wishlistRepository.findByUserUserId(userId)
                  .map(wishlist -> wishlist.getProducts().stream()
                          .anyMatch(p -> p.getProductId().equals(productId)))
                  .orElse(false);
     }

     private ProductDTO toProductDTO(Product product) {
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
          if (product.getUser() != null) {
               dto.setSellerId(product.getUser().getUserId());
               dto.setSellerName(product.getUser().getUserName());
               dto.setSellerIsDisabilityOwned(product.getUser().getIsDisabilityOwned());
               dto.setSellerDisabilityDescription(product.getUser().getDisabilityDescription());
          }
          return dto;
     }
}
