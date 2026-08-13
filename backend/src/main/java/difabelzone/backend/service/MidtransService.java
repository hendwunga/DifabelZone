package difabelzone.backend.service;

import difabelzone.backend.dto.response.MidtransChargeResponse;
import difabelzone.backend.dto.response.MidtransReconciliationDTO;
import difabelzone.backend.dto.response.MidtransTransactionStatusDTO;

import java.util.Map;

public interface MidtransService {

     MidtransChargeResponse chargeOrder(String email, Long orderId, String idempotencyKey);

     MidtransTransactionStatusDTO getTransactionStatus(String email, Long orderId);

     MidtransChargeResponse chargeDonation(String email, Long donationId, String idempotencyKey);

     MidtransTransactionStatusDTO getDonationStatus(String email, Long donationId);

     void handleNotification(Map<String, Object> payload);

     MidtransReconciliationDTO reconcilePendingPayments();
}
