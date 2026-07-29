package difabelzone.backend.service.impl;

import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.entity.Product;
import difabelzone.backend.entity.User;
import difabelzone.backend.entity.Wishlist;
import difabelzone.backend.repository.ProductRepository;
import difabelzone.backend.repository.UserRepository;
import difabelzone.backend.repository.WishlistRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import difabelzone.backend.service.WishlistService;

@Service
public class WishlistServiceImpl implements WishlistService {

     private final WishlistRepository wishlistRepository;
     private final UserRepository userRepository;
     private final ProductRepository productRepository;

     public WishlistServiceImpl(WishlistRepository wishlistRepository, UserRepository userRepository, ProductRepository productRepository) {
          this.wishlistRepository = wishlistRepository;
          this.userRepository = userRepository;
          this.productRepository = productRepository;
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
}
