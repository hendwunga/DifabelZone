package difabelzone.backend.repository;

import difabelzone.backend.entity.OrderItem;
import difabelzone.backend.dto.response.TopProductDTO;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

     @Query("""
             SELECT new difabelzone.backend.dto.response.TopProductDTO(
                    oi.product.productId,
                    oi.product.productName,
                    SUM(oi.quantity),
                    SUM(oi.orderedProductPrice * oi.quantity)
             )
             FROM OrderItem oi
             GROUP BY oi.product.productId, oi.product.productName
             ORDER BY SUM(oi.quantity) DESC
             """)
     List<TopProductDTO> findTopSellingProducts(Pageable pageable);
}
