package difabelzone.backend.service;

import difabelzone.backend.dto.response.ReviewDTO;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface ReviewService {
     ReviewDTO createReview(Long productId, Long userId, ReviewDTO reviewDTO);
     ReviewDTO updateReview(Long reviewId, Long userId, ReviewDTO reviewDTO);
     void deleteReview(Long reviewId, Long userId);
     List<ReviewDTO> getReviewsByProduct(Long productId);
      Double getAverageRating(Long productId);
      Double getAverageAccessibilityScore(Long productId);

      Map<Long, Double> getAverageAccessibilityScores(Collection<Long> productIds);

      Map<Long, Double> getAverageRatings(Collection<Long> productIds);
}
