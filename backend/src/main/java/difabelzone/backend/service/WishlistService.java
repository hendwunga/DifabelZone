package difabelzone.backend.service;

import difabelzone.backend.dto.response.ProductDTO;

import java.util.List;

public interface WishlistService {
     List<Long> getWishlistProductIds(Long userId);
     List<ProductDTO> getWishlistProducts(Long userId);
     void addToWishlist(Long userId, Long productId);
     void removeFromWishlist(Long userId, Long productId);
     boolean isInWishlist(Long userId, Long productId);
}
