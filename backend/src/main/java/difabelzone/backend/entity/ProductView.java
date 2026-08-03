package difabelzone.backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDateTime;

@Entity
@Table(name = "product_view_history")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProductView {

     @Id
     @GeneratedValue(strategy = GenerationType.IDENTITY)
     private Long viewId;

     @ManyToOne
     @JoinColumn(name = "user_id")
     @ToString.Exclude
     private User user;

     @ManyToOne
     @JoinColumn(name = "product_id")
     @ToString.Exclude
     private Product product;

     private LocalDateTime viewedAt;

     public ProductView(User user, Product product) {
          this.user = user;
          this.product = product;
          this.viewedAt = LocalDateTime.now();
     }
}
