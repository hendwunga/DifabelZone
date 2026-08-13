package difabelzone.backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(name = "payments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Payment {

     @Id
     @GeneratedValue(strategy = GenerationType.IDENTITY)
     private Long paymentId;

      @OneToOne(mappedBy = "payment", cascade = { CascadeType.PERSIST, CascadeType.MERGE })
      @ToString.Exclude
      private Order order;

     private String paymentMethod;

     private String pgPaymentId;
     private String pgStatus;
     private String pgResponseMessage;

     private String pgName;

     @Column(name = "pg_snap_token")
     private String pgSnapToken;

     @Column(name = "pg_redirect_url")
     private String pgRedirectUrl;

     @Column(name = "idempotency_key", length = 64)
     private String idempotencyKey;


     public Payment(String paymentMethod, String pgPaymentId, String pgStatus,
                    String pgResponseMessage, String pgName) {
          this.paymentMethod = paymentMethod;
          this.pgPaymentId = pgPaymentId;
          this.pgStatus = pgStatus;
          this.pgResponseMessage = pgResponseMessage;
          this.pgName = pgName;
     }
}
