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
@Table(name = "cart_items")
@NoArgsConstructor
@AllArgsConstructor
public class CartItem {

     @Id
     @GeneratedValue(strategy = GenerationType.IDENTITY)
     private Long cartItemId;

      @ManyToOne
      @JoinColumn(name="cart_id")
      @ToString.Exclude
      private Cart cart;

      @ManyToOne
      @JoinColumn(name="product_id")
      @ToString.Exclude
      private Product product;

     private Integer quantity;
     private BigDecimal discount;
     private BigDecimal productPrice;

}
