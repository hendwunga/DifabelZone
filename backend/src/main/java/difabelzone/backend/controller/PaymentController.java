package difabelzone.backend.controller;

import difabelzone.backend.dto.response.MessageResponse;
import difabelzone.backend.dto.response.MidtransChargeResponse;
import difabelzone.backend.dto.response.MidtransReconciliationDTO;
import difabelzone.backend.dto.response.MidtransTransactionStatusDTO;
import difabelzone.backend.service.MidtransService;
import difabelzone.backend.util.AuthUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@Tag(name = "Payment", description = "Midtrans payment integration (Snap, status polling, webhook)")
public class PaymentController {

     private final MidtransService midtransService;
     private final AuthUtil authUtil;

     public PaymentController(MidtransService midtransService, AuthUtil authUtil) {
          this.midtransService = midtransService;
          this.authUtil = authUtil;
     }

     @Operation(summary = "Charge order via Midtrans Snap", description = "Create a Midtrans Snap transaction for the given order and return the snap token + redirect URL. Send an optional Idempotency-Key header to make retries return the same transaction instead of creating a new one.")
     @PostMapping("/users/orders/{orderId}/midtrans/charge")
     public ResponseEntity<MidtransChargeResponse> charge(@PathVariable Long orderId,
                                                          @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
          MidtransChargeResponse response = midtransService.chargeOrder(authUtil.loggedInEmail(), orderId, idempotencyKey);
          return new ResponseEntity<>(response, HttpStatus.CREATED);
     }

     @Operation(summary = "Get Midtrans transaction status", description = "Query the current Midtrans transaction status for an order (used for polling)")
     @GetMapping("/users/orders/{orderId}/midtrans/status")
     public ResponseEntity<MidtransTransactionStatusDTO> status(@PathVariable Long orderId) {
          MidtransTransactionStatusDTO status = midtransService.getTransactionStatus(authUtil.loggedInEmail(), orderId);
          return ResponseEntity.ok(status);
     }

     @Operation(summary = "Charge donation via Midtrans Snap", description = "Create a Midtrans Snap transaction for the given donation and return the snap token + redirect URL. Send an optional Idempotency-Key header to make retries return the same transaction instead of creating a new one.")
     @PostMapping("/users/donations/{donationId}/midtrans/charge")
     public ResponseEntity<MidtransChargeResponse> chargeDonation(@PathVariable Long donationId,
                                                                  @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
          MidtransChargeResponse response = midtransService.chargeDonation(authUtil.loggedInEmail(), donationId, idempotencyKey);
          return new ResponseEntity<>(response, HttpStatus.CREATED);
     }

     @Operation(summary = "Get Midtrans transaction status for a donation", description = "Query the current Midtrans transaction status for a donation (used for polling)")
     @GetMapping("/users/donations/{donationId}/midtrans/status")
     public ResponseEntity<MidtransTransactionStatusDTO> donationStatus(@PathVariable Long donationId) {
          MidtransTransactionStatusDTO status = midtransService.getDonationStatus(authUtil.loggedInEmail(), donationId);
          return ResponseEntity.ok(status);
     }

     @Operation(summary = "Midtrans payment notification webhook", description = "Receives payment notifications from Midtrans (public, signature verified)")
     @PostMapping("/public/payments/midtrans/notification")
     public ResponseEntity<MessageResponse> notification(@RequestBody Map<String, Object> payload) {
          midtransService.handleNotification(payload);
          return ResponseEntity.ok(new MessageResponse("Notification processed"));
     }

     @Operation(summary = "Reconcile pending Midtrans payments", description = "Query Midtrans for all PENDING orders and donations and apply their real status, so stuck payments are resolved without relying only on the webhook (Admin only)")
     @PostMapping("/admin/payments/reconcile")
     public ResponseEntity<MidtransReconciliationDTO> reconcile() {
          return ResponseEntity.ok(midtransService.reconcilePendingPayments());
     }
}
