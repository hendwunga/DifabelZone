package difabelzone.backend.service.impl;

import difabelzone.backend.exception.APIException;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.entity.Product;
import difabelzone.backend.entity.Review;
import difabelzone.backend.entity.User;
import difabelzone.backend.dto.response.ReviewDTO;
import difabelzone.backend.repository.ProductRepository;
import difabelzone.backend.repository.ReviewRepository;
import difabelzone.backend.repository.UserRepository;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import difabelzone.backend.service.ReviewService;

@Service
public class ReviewServiceImpl implements ReviewService {

     private final ReviewRepository reviewRepository;
     private final ProductRepository productRepository;
     private final UserRepository userRepository;
     private final ModelMapper modelMapper;

     public ReviewServiceImpl(ReviewRepository reviewRepository, ProductRepository productRepository, UserRepository userRepository, ModelMapper modelMapper) {
          this.reviewRepository = reviewRepository;
          this.productRepository = productRepository;
          this.userRepository = userRepository;
          this.modelMapper = modelMapper;
     }

     @Override
     public ReviewDTO createReview(Long productId, Long userId, ReviewDTO reviewDTO) {
          Product product = productRepository.findById(productId)
                  .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));

          User user = userRepository.findById(userId)
                  .orElseThrow(() -> new ResourceNotFoundException("User", "userId", userId));

          Review existingReview = reviewRepository.findByProductProductIdAndUserUserId(productId, userId);
          if (existingReview != null) {
               throw new APIException("You have already reviewed this product. Use PUT to update.");
          }

            Review review = modelMapper.map(reviewDTO, Review.class);
            review.setProduct(product);
            review.setUser(user);
            review.setAccessibilityRating(reviewDTO.accessibilityRating());

            Review savedReview = reviewRepository.save(review);
            return new ReviewDTO(
                    savedReview.getReviewId(),
                    savedReview.getRating(),
                    savedReview.getComment(),
                    savedReview.getAccessibilityRating(),
                    user.getUserName(),
                    productId
            );
     }

     @Override
     public ReviewDTO updateReview(Long reviewId, Long userId, ReviewDTO reviewDTO) {
          Review review = reviewRepository.findById(reviewId)
                  .orElseThrow(() -> new ResourceNotFoundException("Review", "reviewId", reviewId));

          if (!review.getUser().getUserId().equals(userId)) {
               throw new APIException("You can only update your own review");
          }

            review.setRating(reviewDTO.rating());
            review.setComment(reviewDTO.comment());
            review.setAccessibilityRating(reviewDTO.accessibilityRating());

            Review savedReview = reviewRepository.save(review);
            return new ReviewDTO(
                    savedReview.getReviewId(),
                    savedReview.getRating(),
                    savedReview.getComment(),
                    savedReview.getAccessibilityRating(),
                    review.getUser().getUserName(),
                    review.getProduct().getProductId()
            );
     }

     @Override
     public void deleteReview(Long reviewId, Long userId) {
          Review review = reviewRepository.findById(reviewId)
                  .orElseThrow(() -> new ResourceNotFoundException("Review", "reviewId", reviewId));

          if (!review.getUser().getUserId().equals(userId)) {
               throw new APIException("You can only delete your own review");
          }

          reviewRepository.delete(review);
     }

     @Override
     public List<ReviewDTO> getReviewsByProduct(Long productId) {
          List<Review> reviews = reviewRepository.findByProductProductIdOrderByReviewIdDesc(productId);
            return reviews.stream().map(review -> new ReviewDTO(
                    review.getReviewId(),
                    review.getRating(),
                    review.getComment(),
                    review.getAccessibilityRating(),
                    review.getUser().getUserName(),
                    productId
            )).toList();
     }

      @Override
      public Double getAverageRating(Long productId) {
           List<Review> reviews = reviewRepository.findByProductProductIdOrderByReviewIdDesc(productId);
           if (reviews.isEmpty()) return 0.0;
           double avg = reviews.stream().mapToInt(Review::getRating).average().orElse(0.0);
           return Math.round(avg * 10.0) / 10.0;
      }

      @Override
      public Double getAverageAccessibilityScore(Long productId) {
           List<Review> reviews = reviewRepository.findByProductProductIdOrderByReviewIdDesc(productId);
           List<Integer> scores = reviews.stream()
               .map(Review::getAccessibilityRating)
               .filter(Objects::nonNull)
               .toList();
           if (scores.isEmpty()) return 0.0;
           double avg = scores.stream().mapToInt(Integer::intValue).average().orElse(0.0);
           return Math.round(avg * 10.0) / 10.0;
      }

      @Override
      public Map<Long, Double> getAverageAccessibilityScores(Collection<Long> productIds) {
           if (productIds == null || productIds.isEmpty()) {
                return Map.of();
           }
           return reviewRepository.findAverageAccessibilityScores(productIds).stream()
                   .collect(Collectors.toMap(
                           ReviewRepository.AccessibilityScoreProjection::getProductId,
                           p -> roundToOneDecimal(p.getScore())));
      }

      @Override
      public Map<Long, Double> getAverageRatings(Collection<Long> productIds) {
           if (productIds == null || productIds.isEmpty()) {
                return Map.of();
           }
           return reviewRepository.findAverageRatings(productIds).stream()
                   .collect(Collectors.toMap(
                           ReviewRepository.RatingProjection::getProductId,
                           p -> roundToOneDecimal(p.getRating())));
      }

      private Double roundToOneDecimal(Double value) {
           if (value == null) {
                return 0.0;
           }
           return Math.round(value * 10.0) / 10.0;
      }
}
