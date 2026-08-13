package difabelzone.backend.repository;

import difabelzone.backend.entity.Category;
import difabelzone.backend.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;


@Repository
public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {
     Page<Product> findByCategoryOrderByPriceAsc(Category category, Pageable pageDetails);

     Page<Product> findByProductNameLikeIgnoreCase(String keyword, Pageable pageDetails);

     Page<Product> findByUserUserId(Long userId, Pageable pageDetails);

     long countByUserUserId(Long userId);

     @Query("select p from Product p join p.accessibilityAttributes a " +
             "where a.name in :names and p.productId != :productId")
     List<Product> findSimilarByAccessibility(@Param("names") List<String> names,
                                              @Param("productId") Long productId);

     @Modifying
     @Query("UPDATE Product p SET p.quantity = p.quantity - :quantity " +
             "WHERE p.productId = :productId AND p.quantity >= :quantity")
     int decrementStock(@Param("productId") Long productId, @Param("quantity") int quantity);
}
