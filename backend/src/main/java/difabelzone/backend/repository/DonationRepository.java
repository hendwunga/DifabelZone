package difabelzone.backend.repository;

import difabelzone.backend.entity.Donation;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface DonationRepository extends JpaRepository<Donation, Long> {
    List<Donation> findByWishlistWishlistIdOrderByDonatedAtDesc(Long wishlistId);
    List<Donation> findByDonorUserIdOrderByDonatedAtDesc(Long donorId);

    @Query("SELECT COALESCE(SUM(d.amount), 0) FROM Donation d WHERE d.wishlist.wishlistId = :wishlistId")
    BigDecimal sumAmountByWishlistId(Long wishlistId);

    List<Donation> findByPgStatusAndConfirmed(String pgStatus, boolean confirmed);

    Page<Donation> findByPgStatusAndConfirmed(String pgStatus, boolean confirmed, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM Donation d WHERE d.donationId = :donationId")
    Optional<Donation> findByIdForUpdate(@Param("donationId") Long donationId);

    Optional<Donation> findByIdempotencyKey(String idempotencyKey);
}
