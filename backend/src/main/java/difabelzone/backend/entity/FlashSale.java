package difabelzone.backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDateTime;

@Entity
@Table(name = "flash_sales")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class FlashSale {
     @Id
     @GeneratedValue(strategy = GenerationType.IDENTITY)
     private Long flashSaleId;

     private String title;

     private Double discountPercent;

     private LocalDateTime startsAt;

     private LocalDateTime endsAt;

     private boolean isActive;

      @ManyToOne
      @JoinColumn(name = "product_id")
      @ToString.Exclude
      private Product product;
}
