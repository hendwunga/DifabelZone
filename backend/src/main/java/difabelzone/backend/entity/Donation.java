package difabelzone.backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "donations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Donation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long donationId;

    @ManyToOne
    @JoinColumn(name = "wishlist_id", nullable = false)
    @ToString.Exclude
    private DonationWishlist wishlist;

    @ManyToOne
    @JoinColumn(name = "donor_id", nullable = false)
    @ToString.Exclude
    private User donor;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(length = 500)
    private String message;

    @CreationTimestamp
    private LocalDateTime donatedAt;

    @Column(length = 50)
    private String pgName;

    @Column(length = 50)
    private String pgStatus = "PENDING";

    @Column(length = 500)
    private String pgSnapToken;

    @Column(length = 500)
    private String pgRedirectUrl;

    @Column(length = 100)
    private String pgPaymentId;

    @Column(length = 500)
    private String pgResponseMessage;

    @Column(name = "idempotency_key", length = 64)
    private String idempotencyKey;

    @Column(nullable = false)
    private boolean confirmed = false;
}
