package difabelzone.backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "custom_order_status_history")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CustomOrderStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "custom_order_id", nullable = false)
    @ToString.Exclude
    private CustomOrder customOrder;

    @Enumerated(EnumType.STRING)
    @Column(length = 20, nullable = false)
    private CustomOrderStatus status;

    @Column(length = 500)
    private String note;

    @CreationTimestamp
    private LocalDateTime createdAt;
}
