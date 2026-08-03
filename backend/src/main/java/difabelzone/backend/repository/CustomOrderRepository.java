package difabelzone.backend.repository;

import difabelzone.backend.entity.CustomOrder;
import difabelzone.backend.entity.CustomOrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CustomOrderRepository extends JpaRepository<CustomOrder, Long> {

    @EntityGraph(attributePaths = {"customer", "product"})
    @Query("SELECT c FROM CustomOrder c WHERE c.customer.userId = :customerId")
    List<CustomOrder> findByCustomerUserId(@Param("customerId") Long customerId);

    @EntityGraph(attributePaths = {"customer", "product"})
    Page<CustomOrder> findByStatus(CustomOrderStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"customer", "product"})
    @Override
    Page<CustomOrder> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"customer", "product"})
    @Override
    Optional<CustomOrder> findById(Long id);
}
