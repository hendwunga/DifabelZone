package difabelzone.backend.service;

import difabelzone.backend.dto.response.PagedResponse;
import difabelzone.backend.dto.response.PaymentProofDTO;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface PaymentProofService {

     PaymentProofDTO submitProof(String email, Long orderId, MultipartFile file, String notes) throws IOException;

     PaymentProofDTO getProofByOrder(String email, Long orderId);

     PagedResponse<PaymentProofDTO> getAllProofs(int page, int size);

     PagedResponse<PaymentProofDTO> getPendingProofs(int page, int size);

     PaymentProofDTO approve(Long proofId, String reviewNote, String adminEmail);

     PaymentProofDTO reject(Long proofId, String reviewNote, String adminEmail);
}
