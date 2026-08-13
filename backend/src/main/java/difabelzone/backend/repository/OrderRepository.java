package difabelzone.backend.repository;

import difabelzone.backend.entity.Order;
import difabelzone.backend.entity.OrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

     @Lock(LockModeType.PESSIMISTIC_WRITE)
     @Query("SELECT o FROM Order o WHERE o.orderId = :orderId")
     Optional<Order> findByIdForUpdate(@Param("orderId") Long orderId);

     @Query("SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.orderItems LEFT JOIN FETCH o.address WHERE o.email = :email ORDER BY o.orderDate DESC")
     List<Order> findByEmailWithItems(@Param("email") String email);

     @Query(value = "SELECT o FROM Order o WHERE o.email = :email",
            countQuery = "SELECT COUNT(o) FROM Order o WHERE o.email = :email")
     Page<Order> findByEmailPaginated(@Param("email") String email, Pageable pageable);

     List<Order> findByOrderDateBetweenOrderByOrderDateAsc(LocalDate start, LocalDate end);

     @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o")
     BigDecimal calculateTotalRevenue();

     List<Order> findTop5ByOrderByOrderIdDesc();

     List<Order> findByPaymentPgStatusAndOrderStatus(String pgStatus, OrderStatus orderStatus);

     Page<Order> findByPaymentPgStatusAndOrderStatus(String pgStatus, OrderStatus orderStatus, Pageable pageable);
}
