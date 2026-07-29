package difabelzone.backend.entity;


import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "carts")
public class Cart {
     @Id
     @GeneratedValue(strategy = GenerationType.IDENTITY)
     private Long cartId;

     @Version
     @Column(name = "version")
     private Long version;

       @OneToOne
       @JoinColumn(name = "user_id")
      @ToString.Exclude
      private User user;

      @OneToMany(mappedBy = "cart", cascade = {CascadeType.PERSIST, CascadeType.MERGE, CascadeType.REMOVE}, orphanRemoval = true)
      @ToString.Exclude
      private List<CartItem> cartItems = new ArrayList<>();

     private BigDecimal totalPrice = BigDecimal.ZERO;
}
