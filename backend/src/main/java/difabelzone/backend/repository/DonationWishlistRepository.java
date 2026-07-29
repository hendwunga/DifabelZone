package difabelzone.backend.repository;

import difabelzone.backend.entity.DonationWishlist;
import difabelzone.backend.entity.DonationWishlist.WishlistStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DonationWishlistRepository extends JpaRepository<DonationWishlist, Long> {
    List<DonationWishlist> findByUserUserId(Long userId);
    Page<DonationWishlist> findByStatus(WishlistStatus status, Pageable pageable);
    Page<DonationWishlist> findAll(Pageable pageable);
}
