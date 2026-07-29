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
@Table(name = "messages")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Message {
     @Id
     @GeneratedValue(strategy = GenerationType.IDENTITY)
     private Long messageId;

      @ManyToOne
      @JoinColumn(name = "sender_id")
      @ToString.Exclude
      private User sender;

      @ManyToOne
      @JoinColumn(name = "receiver_id")
      @ToString.Exclude
      private User receiver;

      @ManyToOne
      @JoinColumn(name = "product_id")
      @ToString.Exclude
      private Product product;

     @Column(nullable = false, columnDefinition = "TEXT")
     private String content;

     private boolean isRead;

     @CreationTimestamp
     private LocalDateTime sentAt;
}
