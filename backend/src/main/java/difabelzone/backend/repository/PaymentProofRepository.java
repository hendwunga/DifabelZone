package difabelzone.backend.repository;

import difabelzone.backend.entity.PaymentProof;
import difabelzone.backend.entity.ProofStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PaymentProofRepository extends JpaRepository<PaymentProof, Long> {

     Optional<PaymentProof> findByOrderOrderId(Long orderId);

     Page<PaymentProof> findByStatus(ProofStatus status, Pageable pageable);
}
