package difabelzone.backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "custom_orders")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CustomOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long customOrderId;

    @ManyToOne
    @JoinColumn(name = "customer_id", nullable = false)
    @ToString.Exclude
    private User customer;

    @ManyToOne
    @JoinColumn(name = "product_id")
    @ToString.Exclude
    private Product product;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(nullable = false, length = 50)
    private String size;

    @Column(nullable = false)
    private Integer quantity;

    @Column(precision = 12, scale = 2)
    private BigDecimal budgetMax;

    @Column(length = 500)
    private String referenceImage;

    private LocalDate estimatedDeliveryDate;

    @Column(precision = 12, scale = 2)
    private BigDecimal quotedPrice;

    @Column(length = 500)
    private String quoteNote;

    @Enumerated(EnumType.STRING)
    @Column(length = 20, nullable = false)
    private CustomOrderStatus status = CustomOrderStatus.PENDING;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "customOrder", cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @ToString.Exclude
    private java.util.List<CustomOrderStatusHistory> statusHistory = new java.util.ArrayList<>();
}
