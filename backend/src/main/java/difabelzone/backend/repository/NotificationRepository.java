package difabelzone.backend.repository;

import difabelzone.backend.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
     List<Notification> findByUserUserIdOrderByCreatedAtDesc(Long userId);
     Page<Notification> findByUserUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);
     long countByUserUserIdAndIsReadFalse(Long userId);

     @Query("SELECT COUNT(n) FROM Notification n WHERE n.isRead = false")
     long countAllUnread();
}
