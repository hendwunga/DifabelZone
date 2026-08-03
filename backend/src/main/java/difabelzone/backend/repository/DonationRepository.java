package difabelzone.backend.repository;

import difabelzone.backend.entity.Donation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface DonationRepository extends JpaRepository<Donation, Long> {
    List<Donation> findByWishlistWishlistIdOrderByDonatedAtDesc(Long wishlistId);
    List<Donation> findByDonorUserIdOrderByDonatedAtDesc(Long donorId);

    @Query("SELECT COALESCE(SUM(d.amount), 0) FROM Donation d WHERE d.wishlist.wishlistId = :wishlistId")
    BigDecimal sumAmountByWishlistId(Long wishlistId);

    List<Donation> findByPgStatusAndConfirmed(String pgStatus, boolean confirmed);
}
