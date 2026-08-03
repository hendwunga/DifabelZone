package difabelzone.backend.repository;

import difabelzone.backend.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {
     List<Review> findByProductProductIdOrderByReviewIdDesc(Long productId);
     Review findByProductProductIdAndUserUserId(Long productId, Long userId);

     @Query("select r.product.productId as productId, avg(r.accessibilityRating) as score " +
             "from Review r where r.product.productId in :productIds and r.accessibilityRating is not null " +
             "group by r.product.productId")
     List<AccessibilityScoreProjection> findAverageAccessibilityScores(@Param("productIds") Collection<Long> productIds);

     @Query("select r.product.productId as productId, avg(r.rating) as rating " +
             "from Review r where r.product.productId in :productIds " +
             "group by r.product.productId")
     List<RatingProjection> findAverageRatings(@Param("productIds") Collection<Long> productIds);

     interface AccessibilityScoreProjection {
          Long getProductId();
          Double getScore();
     }

     interface RatingProjection {
          Long getProductId();
          Double getRating();
     }
}
