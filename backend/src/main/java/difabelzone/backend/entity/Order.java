package difabelzone.backend.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.BatchSize;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Order {

     @Id
     @GeneratedValue(strategy = GenerationType.IDENTITY)
     private Long orderId;

     @Version
     @Column(name = "version")
     private Long version;

     @Email
     @Column(nullable = false)
     private String email;

      @OneToMany(mappedBy = "order", cascade = { CascadeType.PERSIST, CascadeType.MERGE })
      @BatchSize(size = 30)
      @ToString.Exclude
      private List<OrderItem> orderItems = new ArrayList<>();

      private LocalDate orderDate;

      @OneToOne
      @JoinColumn(name = "payment_id")
      @ToString.Exclude
      private Payment payment;

     private BigDecimal totalAmount;

     @Column(name = "coupon_code", length = 50)
     private String couponCode;

     @Column(name = "coupon_discount", precision = 10, scale = 2)
     private BigDecimal couponDiscount;

     @Enumerated(EnumType.STRING)
     @Column(length = 30)
     private OrderStatus orderStatus;

      @ManyToOne
      @JoinColumn(name = "address_id")
      @ToString.Exclude
      private Address address;
}
