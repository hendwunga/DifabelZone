package difabelzone.backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "wishlists")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Wishlist {
     @Id
     @GeneratedValue(strategy = GenerationType.IDENTITY)
     private Long wishlistId;

      @OneToOne
      @JoinColumn(name = "user_id", unique = true)
      @ToString.Exclude
      private User user;

      @ManyToMany
      @JoinTable(
              name = "wishlist_items",
              joinColumns = @JoinColumn(name = "wishlist_id"),
              inverseJoinColumns = @JoinColumn(name = "product_id")
      )
      @ToString.Exclude
      private List<Product> products = new ArrayList<>();
}
