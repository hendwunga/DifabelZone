package difabelzone.backend.service.impl;

import difabelzone.backend.dto.response.MidtransChargeResponse;
import difabelzone.backend.dto.response.MidtransReconciliationDTO;
import difabelzone.backend.dto.response.MidtransTransactionStatusDTO;
import difabelzone.backend.entity.Donation;
import difabelzone.backend.entity.DonationWishlist;
import difabelzone.backend.entity.Notification;
import difabelzone.backend.entity.Order;
import difabelzone.backend.entity.OrderStatus;
import difabelzone.backend.entity.Payment;
import difabelzone.backend.entity.User;
import difabelzone.backend.exception.APIException;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.repository.DonationRepository;
import difabelzone.backend.repository.DonationWishlistRepository;
import difabelzone.backend.repository.OrderRepository;
import difabelzone.backend.repository.UserRepository;
import difabelzone.backend.service.EmailService;
import difabelzone.backend.service.MidtransService;
import difabelzone.backend.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientResponseException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class MidtransServiceImpl implements MidtransService {

    private static final Logger log = LoggerFactory.getLogger(MidtransServiceImpl.class);

    private static final String DONATION_ORDER_PREFIX = "DON-";

    private final MidtransApiClient midtransApiClient;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final DonationRepository donationRepository;
    private final DonationWishlistRepository wishlistRepository;
    private final NotificationService notificationService;
    private final EmailService emailService;

    public MidtransServiceImpl(MidtransApiClient midtransApiClient, OrderRepository orderRepository,
                               UserRepository userRepository, DonationRepository donationRepository,
                               DonationWishlistRepository wishlistRepository,
                               NotificationService notificationService, EmailService emailService) {
        this.midtransApiClient = midtransApiClient;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.donationRepository = donationRepository;
        this.wishlistRepository = wishlistRepository;
        this.notificationService = notificationService;
        this.emailService = emailService;
    }

    @Override
    public MidtransChargeResponse chargeOrder(String email, Long orderId) {
        Order order = findOwnedOrder(email, orderId);
        Payment payment = order.getPayment();
        if (payment == null) {
            throw new APIException("Payment not found for order " + orderId);
        }

        if (!midtransApiClient.isEnabled()) {
            log.info("DEV MODE (Midtrans not configured): returning mock Snap token for order {}", orderId);
            String mockToken = "dev-mock-token-" + UUID.randomUUID();
            payment.setPgName("MIDTRANS");
            payment.setPgStatus("PENDING");
            payment.setPgSnapToken(mockToken);
            payment.setPgRedirectUrl(null);
            order.setOrderStatus(OrderStatus.PENDING_PAYMENT);
            orderRepository.save(order);
            return new MidtransChargeResponse(orderId, mockToken, null, order.getTotalAmount());
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("order_id", orderId.toString());
        details.put("gross_amount", order.getTotalAmount().setScale(0, RoundingMode.HALF_UP).longValue());
        payload.put("transaction_details", details);

        userRepository.findByEmail(email).ifPresent(user -> {
            Map<String, Object> customer = new LinkedHashMap<>();
            customer.put("first_name", user.getUserName());
            customer.put("email", user.getEmail());
            payload.put("customer_details", customer);
        });

        try {
            Map<String, Object> response = midtransApiClient.createSnapTransaction(payload);
            String token = (String) response.get("token");
            String redirectUrl = (String) response.get("redirect_url");
            String transactionId = (String) response.get("transaction_id");

            payment.setPgName("MIDTRANS");
            payment.setPgPaymentId(transactionId);
            payment.setPgStatus("PENDING");
            payment.setPgResponseMessage((String) response.getOrDefault("status_message", "Snap transaction created"));
            payment.setPgSnapToken(token);
            payment.setPgRedirectUrl(redirectUrl);
            order.setOrderStatus(OrderStatus.PENDING_PAYMENT);
            orderRepository.save(order);

            log.info("Midtrans Snap transaction created for order {}: token={}, transactionId={}", orderId, token, transactionId);
            return new MidtransChargeResponse(orderId, token, redirectUrl, order.getTotalAmount());
        } catch (RestClientResponseException e) {
            throw new APIException("Midtrans payment creation failed: " + e.getResponseBodyAsString());
        }
    }

    @Override
    public MidtransTransactionStatusDTO getTransactionStatus(String email, Long orderId) {
        Order order = findOwnedOrder(email, orderId);

        if (!midtransApiClient.isEnabled()) {
            log.info("DEV MODE (Midtrans not configured): returning local status for order {}", orderId);
            return new MidtransTransactionStatusDTO(orderId, order.getPayment() != null ? order.getPayment().getPgStatus() : null,
                    null, null, "Dev mode: no Midtrans transaction");
        }

        try {
            Map<String, Object> response = midtransApiClient.getTransactionStatus(orderId.toString());
            applyStatus(order, response);
            return new MidtransTransactionStatusDTO(
                    orderId,
                    (String) response.get("transaction_status"),
                    (String) response.get("payment_type"),
                    (String) response.get("transaction_id"),
                    (String) response.get("status_message"));
        } catch (RestClientResponseException e) {
            throw new APIException("Failed to query Midtrans transaction: " + e.getResponseBodyAsString());
        }
    }

    @Override
    public MidtransChargeResponse chargeDonation(String email, Long donationId) {
        Donation donation = findOwnedDonation(email, donationId);
        if (donation.getWishlist().getStatus() != DonationWishlist.WishlistStatus.ACTIVE) {
            throw new APIException("This wishlist is no longer accepting donations");
        }
        if (donation.isConfirmed()) {
            throw new APIException("Donation is already confirmed");
        }

        if (!midtransApiClient.isEnabled()) {
            log.info("DEV MODE (Midtrans not configured): returning mock Snap token for donation {}", donationId);
            String mockToken = "dev-mock-token-" + UUID.randomUUID();
            donation.setPgName("MIDTRANS");
            donation.setPgStatus("PENDING");
            donation.setPgSnapToken(mockToken);
            donation.setPgRedirectUrl(null);
            donationRepository.save(donation);
            return new MidtransChargeResponse(donationId, mockToken, null, donation.getAmount());
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("order_id", DONATION_ORDER_PREFIX + donationId);
        details.put("gross_amount", donation.getAmount().setScale(0, RoundingMode.HALF_UP).longValue());
        payload.put("transaction_details", details);

        userRepository.findByEmail(email).ifPresent(user -> {
            Map<String, Object> customer = new LinkedHashMap<>();
            customer.put("first_name", user.getUserName());
            customer.put("email", user.getEmail());
            payload.put("customer_details", customer);
        });

        try {
            Map<String, Object> response = midtransApiClient.createSnapTransaction(payload);
            String token = (String) response.get("token");
            String redirectUrl = (String) response.get("redirect_url");
            String transactionId = (String) response.get("transaction_id");

            donation.setPgName("MIDTRANS");
            donation.setPgPaymentId(transactionId);
            donation.setPgStatus("PENDING");
            donation.setPgResponseMessage((String) response.getOrDefault("status_message", "Snap transaction created"));
            donation.setPgSnapToken(token);
            donation.setPgRedirectUrl(redirectUrl);
            donationRepository.save(donation);

            log.info("Midtrans Snap transaction created for donation {}: token={}, transactionId={}", donationId, token, transactionId);
            return new MidtransChargeResponse(donationId, token, redirectUrl, donation.getAmount());
        } catch (RestClientResponseException e) {
            throw new APIException("Midtrans payment creation failed: " + e.getResponseBodyAsString());
        }
    }

    @Override
    public MidtransTransactionStatusDTO getDonationStatus(String email, Long donationId) {
        Donation donation = findOwnedDonation(email, donationId);

        if (!midtransApiClient.isEnabled()) {
            log.info("DEV MODE (Midtrans not configured): returning local status for donation {}", donationId);
            return new MidtransTransactionStatusDTO(donationId,
                    donation.getPgStatus() != null ? donation.getPgStatus() : "PENDING",
                    null, donation.getPgPaymentId(), "Dev mode: no Midtrans transaction");
        }

        try {
            Map<String, Object> response = midtransApiClient.getTransactionStatus(DONATION_ORDER_PREFIX + donationId);
            applyDonationStatus(donation, response);
            return new MidtransTransactionStatusDTO(
                    donationId,
                    (String) response.get("transaction_status"),
                    (String) response.get("payment_type"),
                    (String) response.get("transaction_id"),
                    (String) response.get("status_message"));
        } catch (RestClientResponseException e) {
            throw new APIException("Failed to query Midtrans transaction: " + e.getResponseBodyAsString());
        }
    }

    @Override
    public void handleNotification(Map<String, Object> payload) {
        if (!midtransApiClient.isEnabled()) {
            log.info("DEV MODE (Midtrans not configured): ignoring notification {}", payload);
            return;
        }

        String orderId = String.valueOf(payload.get("order_id"));
        String statusCode = String.valueOf(payload.get("status_code"));
        String grossAmount = String.valueOf(payload.get("gross_amount"));
        String signatureKey = (String) payload.get("signature_key");
        if (!midtransApiClient.verifySignature(orderId, statusCode, grossAmount, signatureKey)) {
            throw new APIException("Invalid Midtrans notification signature");
        }

        if (orderId.startsWith(DONATION_ORDER_PREFIX)) {
            Donation donation = donationRepository.findById(parseDonationId(orderId))
                    .orElseThrow(() -> new ResourceNotFoundException("Donation", "donationId", orderId));
            applyDonationStatus(donation, payload);
        } else {
            Order order = orderRepository.findById(parseOrderId(orderId))
                    .orElseThrow(() -> new ResourceNotFoundException("Order", "orderId", orderId));
            applyStatus(order, payload);
        }
    }

    @Override
    @Transactional
    public MidtransReconciliationDTO reconcilePendingPayments() {
        if (!midtransApiClient.isEnabled()) {
            log.info("DEV MODE (Midtrans not configured): skipping reconciliation");
            return new MidtransReconciliationDTO(0, 0, 0, 0, 0);
        }

        int ordersChecked = 0;
        int ordersUpdated = 0;
        int donationsChecked = 0;
        int donationsUpdated = 0;
        int errors = 0;

        List<Order> pendingOrders = orderRepository
                .findByPaymentPgStatusAndOrderStatus("PENDING", OrderStatus.PENDING_PAYMENT);
        for (Order order : pendingOrders) {
            ordersChecked++;
            try {
                Map<String, Object> response = midtransApiClient.getTransactionStatus(order.getOrderId().toString());
                applyStatus(order, response);
                if (!"PENDING".equalsIgnoreCase(order.getPayment().getPgStatus())) {
                    ordersUpdated++;
                }
                log.info("Reconciled order {} -> {}", order.getOrderId(), order.getPayment().getPgStatus());
            } catch (Exception e) {
                errors++;
                log.warn("Failed to reconcile order {}: {}", order.getOrderId(), e.getMessage());
            }
        }

        List<Donation> pendingDonations = donationRepository.findByPgStatusAndConfirmed("PENDING", false);
        for (Donation donation : pendingDonations) {
            donationsChecked++;
            try {
                Map<String, Object> response = midtransApiClient
                        .getTransactionStatus(DONATION_ORDER_PREFIX + donation.getDonationId());
                applyDonationStatus(donation, response);
                if (!"PENDING".equalsIgnoreCase(donation.getPgStatus())) {
                    donationsUpdated++;
                }
                log.info("Reconciled donation {} -> {}", donation.getDonationId(), donation.getPgStatus());
            } catch (Exception e) {
                errors++;
                log.warn("Failed to reconcile donation {}: {}", donation.getDonationId(), e.getMessage());
            }
        }

        log.info("Midtrans reconciliation finished: {} orders checked ({} updated), {} donations checked ({} updated), {} errors",
                ordersChecked, ordersUpdated, donationsChecked, donationsUpdated, errors);
        return new MidtransReconciliationDTO(ordersChecked, ordersUpdated, donationsChecked, donationsUpdated, errors);
    }

    private void applyStatus(Order order, Map<String, Object> response) {
        String status = (String) response.get("transaction_status");
        if (status == null) {
            throw new APIException("Missing transaction_status in Midtrans response");
        }

        Payment payment = order.getPayment();
        if (payment == null) {
            throw new APIException("Payment not found for order " + order.getOrderId());
        }

        payment.setPgName("MIDTRANS");
        payment.setPgPaymentId((String) response.getOrDefault("transaction_id", payment.getPgPaymentId()));
        payment.setPgStatus(status);
        payment.setPgResponseMessage((String) response.getOrDefault("status_message", status));

        boolean paid = "capture".equalsIgnoreCase(status) || "settlement".equalsIgnoreCase(status);
        boolean failed = "deny".equalsIgnoreCase(status) || "cancel".equalsIgnoreCase(status)
                || "expire".equalsIgnoreCase(status) || "failure".equalsIgnoreCase(status);
        if (paid) {
            order.setOrderStatus(OrderStatus.ORDER_ACCEPTED);
            notifyUser(order, "Payment for order #" + order.getOrderId() + " received. Your order is accepted!");
        } else if (failed) {
            order.setOrderStatus(OrderStatus.CANCELLED);
            notifyUser(order, "Payment for order #" + order.getOrderId() + " failed (" + status + "). Order cancelled.");
        } else {
            order.setOrderStatus(OrderStatus.PENDING_PAYMENT);
        }
        orderRepository.save(order);
    }

    private void applyDonationStatus(Donation donation, Map<String, Object> response) {
        String status = (String) response.get("transaction_status");
        if (status == null) {
            throw new APIException("Missing transaction_status in Midtrans response");
        }

        donation.setPgName("MIDTRANS");
        donation.setPgPaymentId((String) response.getOrDefault("transaction_id", donation.getPgPaymentId()));
        donation.setPgStatus(status);
        donation.setPgResponseMessage((String) response.getOrDefault("status_message", status));

        boolean paid = "capture".equalsIgnoreCase(status) || "settlement".equalsIgnoreCase(status);
        if (paid) {
            confirmDonation(donation);
        }
        donationRepository.save(donation);
    }

    private void confirmDonation(Donation donation) {
        if (donation.isConfirmed()) {
            return;
        }

        DonationWishlist wishlist = donation.getWishlist();
        if (wishlist.getStatus() != DonationWishlist.WishlistStatus.ACTIVE
                && wishlist.getStatus() != DonationWishlist.WishlistStatus.FUNDED) {
            throw new APIException("This wishlist is no longer accepting donations");
        }

        donation.setConfirmed(true);
        BigDecimal newTotal = wishlist.getCollectedAmount().add(donation.getAmount());
        wishlist.setCollectedAmount(newTotal);
        if (newTotal.compareTo(wishlist.getTargetAmount()) >= 0) {
            wishlist.setStatus(DonationWishlist.WishlistStatus.FUNDED);
        }
        wishlistRepository.save(wishlist);

        User donor = donation.getDonor();
        notificationService.sendNotification(wishlist.getUser(),
                "You received a donation of Rp" + donation.getAmount() + " for \"" + wishlist.getTitle() + "\" from " + donor.getUserName(),
                Notification.NotificationType.SYSTEM);
        notificationService.sendNotification(donor,
                "Thank you! Your donation of Rp" + donation.getAmount() + " to \"" + wishlist.getTitle() + "\" has been confirmed.",
                Notification.NotificationType.SYSTEM);
        emailService.sendDonationThankYou(donor.getEmail(), donor.getUserName(),
                wishlist.getTitle(), donation.getAmount());

        log.info("Donation {} confirmed for wishlist {}", donation.getDonationId(), wishlist.getWishlistId());
    }

    private Donation findOwnedDonation(String email, Long donationId) {
        Donation donation = donationRepository.findById(donationId)
                .orElseThrow(() -> new ResourceNotFoundException("Donation", "donationId", donationId));
        if (donation.getDonor().getEmail() != null && !donation.getDonor().getEmail().equalsIgnoreCase(email)) {
            throw new APIException("Donation does not belong to the current user");
        }
        return donation;
    }

    private void notifyUser(Order order, String message) {
        userRepository.findByEmail(order.getEmail()).ifPresent(user ->
                notificationService.sendNotification(user, message, Notification.NotificationType.ORDER));
    }

    private Order findOwnedOrder(String email, Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "orderId", orderId));
        if (order.getEmail() != null && !order.getEmail().equalsIgnoreCase(email)) {
            throw new APIException("Order does not belong to the current user");
        }
        return order;
    }

    private Long parseOrderId(String orderId) {
        try {
            return Long.parseLong(orderId);
        } catch (NumberFormatException e) {
            throw new APIException("Invalid order id in notification: " + orderId);
        }
    }

    private Long parseDonationId(String orderId) {
        String id = orderId.startsWith(DONATION_ORDER_PREFIX) ? orderId.substring(DONATION_ORDER_PREFIX.length()) : orderId;
        try {
            return Long.parseLong(id);
        } catch (NumberFormatException e) {
            throw new APIException("Invalid donation id in notification: " + orderId);
        }
    }
}
