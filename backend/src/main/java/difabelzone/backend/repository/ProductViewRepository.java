package difabelzone.backend.repository;

import difabelzone.backend.entity.ProductView;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductViewRepository extends JpaRepository<ProductView, Long> {

     Optional<ProductView> findByUserUserIdAndProductProductId(Long userId, Long productId);

     List<ProductView> findTop30ByUserUserIdOrderByViewedAtDesc(Long userId);

     List<ProductView> findByUserUserIdOrderByViewedAtDesc(Long userId);

     void deleteByUserUserId(Long userId);
}
