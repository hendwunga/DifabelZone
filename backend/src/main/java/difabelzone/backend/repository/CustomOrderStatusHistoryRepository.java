package difabelzone.backend.repository;

import difabelzone.backend.entity.CustomOrderStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CustomOrderStatusHistoryRepository extends JpaRepository<CustomOrderStatusHistory, Long> {
    List<CustomOrderStatusHistory> findByCustomOrderCustomOrderIdOrderByCreatedAtAsc(Long customOrderId);
}
