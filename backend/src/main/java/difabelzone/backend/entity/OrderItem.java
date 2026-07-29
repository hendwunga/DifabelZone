package difabelzone.backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

@Entity
@Getter
@Setter
@Table(name = "order_items")
@AllArgsConstructor
@NoArgsConstructor
public class OrderItem {

     @Id
     @GeneratedValue(strategy = GenerationType.IDENTITY)
     private Long orderItemId;

      @ManyToOne
      @JoinColumn(name = "product_id")
      @ToString.Exclude
      private Product product;

      @ManyToOne
      @JoinColumn(name = "order_id")
      @ToString.Exclude
      private Order order;

     private Integer quantity;
     private BigDecimal discount;
     private BigDecimal orderedProductPrice;

}
