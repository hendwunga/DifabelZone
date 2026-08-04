package difabelzone.backend.controller;

import difabelzone.backend.dto.response.ReviewDTO;
import difabelzone.backend.service.ReviewService;
import difabelzone.backend.util.AuthUtil;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@Tag(name = "Review", description = "Product reviews and ratings")
public class ReviewController {

     private final ReviewService reviewService;

     private final AuthUtil authUtil;

     public ReviewController(ReviewService reviewService, AuthUtil authUtil) {
          this.reviewService = reviewService;
          this.authUtil = authUtil;
     }

     @Operation(summary = "Get reviews by product", description = "Get all reviews for a product (public)")
     @GetMapping("/public/products/{productId}/reviews")
     public ResponseEntity<List<ReviewDTO>> getReviewsByProduct(@PathVariable Long productId) {
          List<ReviewDTO> reviews = reviewService.getReviewsByProduct(productId);
          return new ResponseEntity<>(reviews, HttpStatus.OK);
     }

     @Operation(summary = "Get average rating", description = "Get average rating for a product (public)")
     @GetMapping("/public/products/{productId}/reviews/average")
     public ResponseEntity<Map<String, Double>> getAverageRating(@PathVariable Long productId) {
          Double average = reviewService.getAverageRating(productId);
          return new ResponseEntity<>(Map.of("averageRating", average), HttpStatus.OK);
     }

     @Operation(summary = "Get average accessibility score", description = "Get average accessibility rating for a product (public)")
     @GetMapping("/public/products/{productId}/reviews/accessibility-average")
     public ResponseEntity<Map<String, Double>> getAverageAccessibilityScore(@PathVariable Long productId) {
          Double average = reviewService.getAverageAccessibilityScore(productId);
          return new ResponseEntity<>(Map.of("averageAccessibilityScore", average), HttpStatus.OK);
     }

     @Operation(summary = "Create review", description = "Add a review for a product (authenticated user)")
     @PostMapping("/users/products/{productId}/reviews")
     public ResponseEntity<ReviewDTO> createReview(@PathVariable Long productId,
                                                   @Valid @RequestBody ReviewDTO reviewDTO) {
          Long userId = authUtil.loggedInUserId();
          ReviewDTO createdReview = reviewService.createReview(productId, userId, reviewDTO);
          return new ResponseEntity<>(createdReview, HttpStatus.CREATED);
     }

     @Operation(summary = "Update review", description = "Update own review")
     @PutMapping("/users/products/{productId}/reviews/{reviewId}")
     public ResponseEntity<ReviewDTO> updateReview(@PathVariable Long productId,
                                                   @PathVariable Long reviewId,
                                                   @Valid @RequestBody ReviewDTO reviewDTO) {
          Long userId = authUtil.loggedInUserId();
          ReviewDTO updatedReview = reviewService.updateReview(reviewId, userId, reviewDTO);
          return new ResponseEntity<>(updatedReview, HttpStatus.OK);
     }

     @Operation(summary = "Delete review", description = "Delete own review")
     @DeleteMapping("/users/products/{productId}/reviews/{reviewId}")
     public ResponseEntity<Map<String, String>> deleteReview(@PathVariable Long productId,
                                                             @PathVariable Long reviewId) {
          Long userId = authUtil.loggedInUserId();
          reviewService.deleteReview(reviewId, userId);
          return new ResponseEntity<>(Map.of("message", "Review deleted successfully"), HttpStatus.OK);
     }
}
