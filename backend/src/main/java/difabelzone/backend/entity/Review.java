package difabelzone.backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(name = "reviews")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Review {
     @Id
     @GeneratedValue(strategy = GenerationType.IDENTITY)
     private Long reviewId;

     private Integer rating;

      private String comment;

      @Column(name = "accessibility_rating")
      private Integer accessibilityRating;

      @ManyToOne
      @JoinColumn(name = "product_id")
      @ToString.Exclude
      private Product product;

      @ManyToOne
      @JoinColumn(name = "user_id")
      @ToString.Exclude
      private User user;
}
