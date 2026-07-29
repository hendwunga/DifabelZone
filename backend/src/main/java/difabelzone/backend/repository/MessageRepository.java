package difabelzone.backend.repository;

import difabelzone.backend.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {

     @Query("SELECT m FROM Message m WHERE (m.sender.userId = :userId1 OR m.receiver.userId = :userId1) ORDER BY m.sentAt DESC")
     List<Message> findByUserInvolved(@Param("userId1") Long userId);

     @Query("SELECT m FROM Message m WHERE " +
            "((m.sender.userId = :user1 AND m.receiver.userId = :user2) OR " +
            "(m.sender.userId = :user2 AND m.receiver.userId = :user1)) ORDER BY m.sentAt ASC")
     List<Message> findConversation(@Param("user1") Long user1, @Param("user2") Long user2);

     long countByReceiverUserIdAndIsReadFalse(Long receiverId);
}
