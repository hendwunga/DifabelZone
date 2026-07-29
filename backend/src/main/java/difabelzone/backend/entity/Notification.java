package difabelzone.backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "notifications")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Notification {
     @Id
     @GeneratedValue(strategy = GenerationType.IDENTITY)
     private Long notificationId;

      @ManyToOne
      @JoinColumn(name = "user_id")
      @ToString.Exclude
      private User user;

     @Column(nullable = false)
     private String message;

     @Enumerated(EnumType.STRING)
     private NotificationType type;

     private boolean isRead;

     @CreationTimestamp
     private LocalDateTime createdAt;

     public enum NotificationType {
          ORDER, PROMO, SYSTEM
     }
}
