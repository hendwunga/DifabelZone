package difabelzone.backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDateTime;

@Entity
@Table(name = "payment_proofs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PaymentProof {

     @Id
     @GeneratedValue(strategy = GenerationType.IDENTITY)
     private Long proofId;

     @OneToOne
     @JoinColumn(name = "order_id", unique = true)
     @ToString.Exclude
     private Order order;

     private String imageUrl;

     @Column(length = 1000)
     private String notes;

     private LocalDateTime submittedAt;

     @Enumerated(EnumType.STRING)
     @Column(length = 20)
     private ProofStatus status;

     private LocalDateTime reviewedAt;

     @Column(length = 1000)
     private String reviewNote;

     public PaymentProof(Order order, String imageUrl, String notes) {
          this.order = order;
          this.imageUrl = imageUrl;
          this.notes = notes;
          this.status = ProofStatus.PENDING;
          this.submittedAt = LocalDateTime.now();
     }
}
