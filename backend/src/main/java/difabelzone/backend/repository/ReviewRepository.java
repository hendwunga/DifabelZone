package difabelzone.backend.repository;

import difabelzone.backend.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {
     List<Review> findByProductProductIdOrderByReviewIdDesc(Long productId);
     Review findByProductProductIdAndUserUserId(Long productId, Long userId);
}
