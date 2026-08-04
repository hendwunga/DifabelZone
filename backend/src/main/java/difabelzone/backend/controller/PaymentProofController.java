package difabelzone.backend.controller;

import difabelzone.backend.config.AppConstants;
import difabelzone.backend.dto.response.PagedResponse;
import difabelzone.backend.dto.response.PaymentProofDTO;
import difabelzone.backend.service.PaymentProofService;
import difabelzone.backend.util.AuthUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@Tag(name = "Payment Proof", description = "Manual bank transfer proof upload and admin verification")
public class PaymentProofController {

     private final PaymentProofService paymentProofService;
     private final AuthUtil authUtil;

     public PaymentProofController(PaymentProofService paymentProofService, AuthUtil authUtil) {
          this.paymentProofService = paymentProofService;
          this.authUtil = authUtil;
     }

     @Operation(summary = "Upload payment proof", description = "Upload a transfer receipt image for an order awaiting manual verification")
     @PostMapping("/users/orders/{orderId}/proof")
     public ResponseEntity<PaymentProofDTO> submitProof(@PathVariable Long orderId,
                                                        @RequestParam("file") MultipartFile file,
                                                        @RequestParam(value = "notes", required = false) String notes) throws IOException {
          PaymentProofDTO proof = paymentProofService.submitProof(authUtil.loggedInEmail(), orderId, file, notes);
          return new ResponseEntity<>(proof, HttpStatus.CREATED);
     }

     @Operation(summary = "Get proof for my order", description = "Get the payment proof of one of the current user's orders")
     @GetMapping("/users/orders/{orderId}/proof")
     public ResponseEntity<PaymentProofDTO> getProof(@PathVariable Long orderId) {
          PaymentProofDTO proof = paymentProofService.getProofByOrder(authUtil.loggedInEmail(), orderId);
          return ResponseEntity.ok(proof);
     }

     @Operation(summary = "List all payment proofs", description = "Admin: list all submitted payment proofs")
     @GetMapping("/admin/payments/proofs")
     public ResponseEntity<PagedResponse<PaymentProofDTO>> getAll(
             @RequestParam(defaultValue = AppConstants.PAGE_NUMBER) int page,
             @RequestParam(defaultValue = AppConstants.PAGE_SIZE) int size) {
          return ResponseEntity.ok(paymentProofService.getAllProofs(page, size));
     }

     @Operation(summary = "List pending payment proofs", description = "Admin: list proofs awaiting verification")
     @GetMapping("/admin/payments/proofs/pending")
     public ResponseEntity<PagedResponse<PaymentProofDTO>> getPending(
             @RequestParam(defaultValue = AppConstants.PAGE_NUMBER) int page,
             @RequestParam(defaultValue = AppConstants.PAGE_SIZE) int size) {
          return ResponseEntity.ok(paymentProofService.getPendingProofs(page, size));
     }

     @Operation(summary = "Approve payment proof", description = "Admin: verify and approve a transfer proof")
     @PostMapping("/admin/payments/proofs/{proofId}/approve")
     public ResponseEntity<PaymentProofDTO> approve(@PathVariable Long proofId,
                                                    @RequestParam(required = false) String reviewNote) {
          PaymentProofDTO proof = paymentProofService.approve(proofId, reviewNote, authUtil.loggedInEmail());
          return ResponseEntity.ok(proof);
     }

     @Operation(summary = "Reject payment proof", description = "Admin: reject a transfer proof (order stays pending so the user can retry)")
     @PostMapping("/admin/payments/proofs/{proofId}/reject")
     public ResponseEntity<PaymentProofDTO> reject(@PathVariable Long proofId,
                                                   @RequestParam(required = false) String reviewNote) {
          PaymentProofDTO proof = paymentProofService.reject(proofId, reviewNote, authUtil.loggedInEmail());
          return ResponseEntity.ok(proof);
     }
}
