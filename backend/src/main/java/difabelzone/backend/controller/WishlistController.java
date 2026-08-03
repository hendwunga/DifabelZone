package difabelzone.backend.controller;

import difabelzone.backend.dto.response.ProductDTO;
import difabelzone.backend.service.WishlistService;
import difabelzone.backend.util.AuthUtil;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@Tag(name = "Wishlist", description = "User wishlist management")
public class WishlistController {

     private final WishlistService wishlistService;

     private final AuthUtil authUtil;

     public WishlistController(WishlistService wishlistService, AuthUtil authUtil) {
          this.wishlistService = wishlistService;
          this.authUtil = authUtil;
     }

     @Operation(summary = "Get my wishlist", description = "Get full product details in the authenticated user's wishlist")
     @GetMapping("/users/wishlist")
     public ResponseEntity<List<ProductDTO>> getMyWishlist() {
          Long userId = authUtil.loggedInUserId();
          List<ProductDTO> products = wishlistService.getWishlistProducts(userId);
          return new ResponseEntity<>(products, HttpStatus.OK);
     }

     @Operation(summary = "Add to wishlist")
     @PostMapping("/users/wishlist/products/{productId}")
     public ResponseEntity<Map<String, String>> addToWishlist(@PathVariable Long productId) {
          Long userId = authUtil.loggedInUserId();
          wishlistService.addToWishlist(userId, productId);
          return new ResponseEntity<>(Map.of("message", "Product added to wishlist"), HttpStatus.OK);
     }

     @Operation(summary = "Remove from wishlist")
     @DeleteMapping("/users/wishlist/products/{productId}")
     public ResponseEntity<Map<String, String>> removeFromWishlist(@PathVariable Long productId) {
          Long userId = authUtil.loggedInUserId();
          wishlistService.removeFromWishlist(userId, productId);
          return new ResponseEntity<>(Map.of("message", "Product removed from wishlist"), HttpStatus.OK);
     }

     @Operation(summary = "Check if product is in wishlist")
     @GetMapping("/users/wishlist/check/{productId}")
     public ResponseEntity<Map<String, Boolean>> checkWishlist(@PathVariable Long productId) {
          Long userId = authUtil.loggedInUserId();
          boolean inWishlist = wishlistService.isInWishlist(userId, productId);
          return new ResponseEntity<>(Map.of("inWishlist", inWishlist), HttpStatus.OK);
     }
}
