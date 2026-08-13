package difabelzone.backend.service;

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
import difabelzone.backend.repository.PaymentRepository;
import difabelzone.backend.repository.UserRepository;
import difabelzone.backend.service.impl.MidtransApiClient;
import difabelzone.backend.service.impl.MidtransServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.web.client.RestClientResponseException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MidtransServiceTest {

    @Mock
    private MidtransApiClient midtransApiClient;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private DonationRepository donationRepository;
    @Mock
    private DonationWishlistRepository wishlistRepository;
    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private EmailService emailService;

    private MidtransServiceImpl midtransService;

    private User user;
    private Order order;
    private Payment payment;
    private DonationWishlist wishlist;
    private Donation donation;

    @BeforeEach
    void setUp() {
        midtransService = new MidtransServiceImpl(midtransApiClient, orderRepository, userRepository,
                donationRepository, wishlistRepository, paymentRepository, notificationService, emailService);

        user = new User("testuser", "test@example.com", "encoded");
        user.setUserId(1L);

        payment = new Payment("MIDTRANS", null, "PENDING", null, "MIDTRANS");

        order = new Order();
        order.setOrderId(1L);
        order.setEmail("test@example.com");
        order.setTotalAmount(BigDecimal.valueOf(180000));
        order.setPayment(payment);
        order.setOrderStatus(OrderStatus.PENDING_PAYMENT);

        wishlist = new DonationWishlist();
        wishlist.setWishlistId(1L);
        wishlist.setUser(user);
        wishlist.setTitle("Test Wishlist");
        wishlist.setTargetAmount(BigDecimal.valueOf(1000000));
        wishlist.setCollectedAmount(BigDecimal.ZERO);
        wishlist.setStatus(DonationWishlist.WishlistStatus.ACTIVE);

        donation = new Donation();
        donation.setDonationId(1L);
        donation.setWishlist(wishlist);
        donation.setDonor(user);
        donation.setAmount(BigDecimal.valueOf(50000));
        donation.setPgStatus("PENDING");
    }

    @Test
    void chargeOrder_success_returnsSnapToken() {
        when(orderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(order));
        when(midtransApiClient.isEnabled()).thenReturn(true);
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        when(midtransApiClient.createSnapTransaction(anyMap()))
                .thenReturn(Map.of("token", "snap-token-123", "redirect_url", "https://snap.example.com/123",
                        "transaction_id", "tx-1", "status_message", "Success"));

        MidtransChargeResponse response = midtransService.chargeOrder("test@example.com", 1L, null);

        assertThat(response.snapToken()).isEqualTo("snap-token-123");
        assertThat(response.redirectUrl()).isEqualTo("https://snap.example.com/123");
        assertThat(response.grossAmount()).isEqualByComparingTo(BigDecimal.valueOf(180000));
        assertThat(payment.getPgStatus()).isEqualTo("PENDING");
        assertThat(payment.getPgSnapToken()).isEqualTo("snap-token-123");
        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.PENDING_PAYMENT);
        verify(orderRepository, times(1)).save(order);
    }

    @Test
    void chargeOrder_orderNotFound_throwsException() {
        when(orderRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> midtransService.chargeOrder("test@example.com", 99L, null))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Order");
    }

    @Test
    void chargeOrder_notOwner_throwsException() {
        when(orderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> midtransService.chargeOrder("other@example.com", 1L, null))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("does not belong");
    }

    @Test
    void chargeOrder_devMode_returnsMockToken() {
        when(orderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(order));
        when(midtransApiClient.isEnabled()).thenReturn(false);

        MidtransChargeResponse response = midtransService.chargeOrder("test@example.com", 1L, null);

        assertThat(response.snapToken()).startsWith("dev-mock-token-");
        assertThat(response.redirectUrl()).isNull();
        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.PENDING_PAYMENT);
        verify(midtransApiClient, never()).createSnapTransaction(anyMap());
    }

    @Test
    void chargeOrder_idempotentRetry_reusesExistingSnapToken() {
        payment.setPgSnapToken("existing-token");
        payment.setPgRedirectUrl("https://snap.example.com/existing");
        when(orderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(order));

        MidtransChargeResponse response = midtransService.chargeOrder("test@example.com", 1L, "order-key-1");

        assertThat(response.snapToken()).isEqualTo("existing-token");
        assertThat(response.redirectUrl()).isEqualTo("https://snap.example.com/existing");
        verify(midtransApiClient, never()).createSnapTransaction(anyMap());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void chargeOrder_idempotencyKeyAlreadyUsedForAnotherPayment_throwsException() {
        Payment otherPayment = new Payment("MIDTRANS", null, "PENDING", null, "MIDTRANS");
        otherPayment.setPaymentId(999L);
        when(orderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(order));
        when(paymentRepository.findByIdempotencyKey("shared-key"))
                .thenReturn(Optional.of(otherPayment));

        assertThatThrownBy(() -> midtransService.chargeOrder("test@example.com", 1L, "shared-key"))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("already been used");
    }

    @Test
    void chargeOrder_idempotencyKeyWithBlankValue_isIgnored() {
        when(orderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(order));
        when(midtransApiClient.isEnabled()).thenReturn(true);
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        when(midtransApiClient.createSnapTransaction(anyMap()))
                .thenReturn(Map.of("token", "snap-token-456", "redirect_url", "https://snap.example.com/456",
                        "transaction_id", "tx-2", "status_message", "Success"));

        midtransService.chargeOrder("test@example.com", 1L, "   ");

        verify(paymentRepository, never()).findByIdempotencyKey(anyString());
        assertThat(payment.getIdempotencyKey()).isNull();
    }

    @Test
    void getTransactionStatus_success_mapsSettlement() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(midtransApiClient.isEnabled()).thenReturn(true);
        when(midtransApiClient.getTransactionStatus("1")).thenReturn(Map.of(
                "transaction_status", "settlement", "payment_type", "bank_transfer",
                "transaction_id", "tx-9", "status_message", "Transaction is settlement"));
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        doNothing().when(notificationService).sendNotification(any(User.class), anyString(), any(Notification.NotificationType.class));

        MidtransTransactionStatusDTO status = midtransService.getTransactionStatus("test@example.com", 1L);

        assertThat(status.transactionStatus()).isEqualTo("settlement");
        assertThat(status.paymentType()).isEqualTo("bank_transfer");
        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.ORDER_ACCEPTED);
        assertThat(payment.getPgStatus()).isEqualTo("settlement");
    }

    @Test
    void handleNotification_invalidSignature_throwsException() {
        when(midtransApiClient.isEnabled()).thenReturn(true);
        when(midtransApiClient.verifySignature(anyString(), anyString(), anyString(), anyString())).thenReturn(false);

        assertThatThrownBy(() -> midtransService.handleNotification(Map.of(
                "order_id", "1", "status_code", "200", "gross_amount", "180000", "signature_key", "bad")))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("signature");
    }

    @Test
    void handleNotification_settlement_updatesOrderAccepted() {
        when(midtransApiClient.isEnabled()).thenReturn(true);
        when(midtransApiClient.verifySignature(anyString(), anyString(), anyString(), anyString())).thenReturn(true);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        doNothing().when(notificationService).sendNotification(any(User.class), anyString(), any(Notification.NotificationType.class));

        midtransService.handleNotification(Map.of(
                "order_id", "1", "status_code", "200", "gross_amount", "180000",
                "signature_key", "sig", "transaction_status", "settlement",
                "transaction_id", "tx-77"));

        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.ORDER_ACCEPTED);
        assertThat(payment.getPgStatus()).isEqualTo("settlement");
        assertThat(payment.getPgPaymentId()).isEqualTo("tx-77");
        verify(notificationService, times(1)).sendNotification(any(User.class), anyString(), any(Notification.NotificationType.class));
    }

    @Test
    void handleNotification_expire_setsOrderCancelled() {
        when(midtransApiClient.isEnabled()).thenReturn(true);
        when(midtransApiClient.verifySignature(anyString(), anyString(), anyString(), anyString())).thenReturn(true);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        midtransService.handleNotification(Map.of(
                "order_id", "1", "status_code", "202", "gross_amount", "180000",
                "signature_key", "sig", "transaction_status", "expire"));

        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(payment.getPgStatus()).isEqualTo("expire");
    }

    @Test
    void chargeDonation_devMode_returnsMockToken() {
        when(donationRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(donation));
        when(midtransApiClient.isEnabled()).thenReturn(false);

        MidtransChargeResponse response = midtransService.chargeDonation("test@example.com", 1L, null);

        assertThat(response.snapToken()).startsWith("dev-mock-token-");
        assertThat(response.grossAmount()).isEqualByComparingTo(BigDecimal.valueOf(50000));
        assertThat(donation.getPgStatus()).isEqualTo("PENDING");
        assertThat(donation.getPgSnapToken()).startsWith("dev-mock-token-");
        verify(midtransApiClient, never()).createSnapTransaction(anyMap());
        verify(donationRepository, times(1)).save(donation);
    }

    @Test
    void chargeDonation_notOwner_throwsException() {
        when(donationRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(donation));

        assertThatThrownBy(() -> midtransService.chargeDonation("other@example.com", 1L, null))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("does not belong");
    }

    @Test
    void chargeDonation_donationNotFound_throwsException() {
        when(donationRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> midtransService.chargeDonation("test@example.com", 99L, null))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Donation");
    }

    @Test
    void chargeDonation_success_returnsSnapToken() {
        when(donationRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(donation));
        when(midtransApiClient.isEnabled()).thenReturn(true);
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        when(midtransApiClient.createSnapTransaction(anyMap()))
                .thenReturn(Map.of("token", "donation-snap-token", "redirect_url", "https://snap.example.com/don",
                        "transaction_id", "tx-don-1", "status_message", "Success"));

        MidtransChargeResponse response = midtransService.chargeDonation("test@example.com", 1L, null);

        assertThat(response.snapToken()).isEqualTo("donation-snap-token");
        assertThat(response.grossAmount()).isEqualByComparingTo(BigDecimal.valueOf(50000));
        assertThat(donation.getPgStatus()).isEqualTo("PENDING");
        assertThat(donation.getPgSnapToken()).isEqualTo("donation-snap-token");
        assertThat(donation.getPgPaymentId()).isEqualTo("tx-don-1");
        verify(donationRepository, times(1)).save(donation);
    }

    @Test
    void chargeDonation_idempotentRetry_reusesExistingSnapToken() {
        donation.setPgSnapToken("existing-donation-token");
        donation.setPgRedirectUrl("https://snap.example.com/don-existing");
        when(donationRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(donation));

        MidtransChargeResponse response = midtransService.chargeDonation("test@example.com", 1L, "don-key-1");

        assertThat(response.snapToken()).isEqualTo("existing-donation-token");
        verify(midtransApiClient, never()).createSnapTransaction(anyMap());
        verify(donationRepository, never()).save(any(Donation.class));
    }

    @Test
    void chargeDonation_idempotencyKeyAlreadyUsedForAnotherDonation_throwsException() {
        Donation otherDonation = new Donation();
        otherDonation.setDonationId(777L);
        otherDonation.setWishlist(wishlist);
        otherDonation.setDonor(user);
        otherDonation.setAmount(BigDecimal.valueOf(1000));
        when(donationRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(donation));
        when(donationRepository.findByIdempotencyKey("don-shared-key"))
                .thenReturn(Optional.of(otherDonation));

        assertThatThrownBy(() -> midtransService.chargeDonation("test@example.com", 1L, "don-shared-key"))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("already been used");
    }

    @Test
    void getDonationStatus_devMode_returnsLocalStatus() {
        when(donationRepository.findById(1L)).thenReturn(Optional.of(donation));
        when(midtransApiClient.isEnabled()).thenReturn(false);

        MidtransTransactionStatusDTO status = midtransService.getDonationStatus("test@example.com", 1L);

        assertThat(status.transactionStatus()).isEqualTo("PENDING");
        assertThat(status.orderId()).isEqualTo(1L);
        verify(midtransApiClient, never()).getTransactionStatus(anyString());
    }

    @Test
    void handleNotification_donationSettlement_confirmsAndAddsToCollected() {
        when(midtransApiClient.isEnabled()).thenReturn(true);
        when(midtransApiClient.verifySignature(anyString(), anyString(), anyString(), anyString())).thenReturn(true);
        when(donationRepository.findById(1L)).thenReturn(Optional.of(donation));
        when(donationRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(donation));
        when(wishlistRepository.save(any(DonationWishlist.class))).thenReturn(wishlist);
        doNothing().when(notificationService).sendNotification(any(User.class), anyString(), any(Notification.NotificationType.class));
        doNothing().when(emailService).sendDonationThankYou(anyString(), anyString(), anyString(), any());

        midtransService.handleNotification(Map.of(
                "order_id", "DON-1", "status_code", "200", "gross_amount", "50000",
                "signature_key", "sig", "transaction_status", "settlement",
                "transaction_id", "tx-don-77"));

        assertThat(wishlist.getCollectedAmount()).isEqualByComparingTo(BigDecimal.valueOf(50000));
        assertThat(wishlist.getStatus()).isEqualTo(DonationWishlist.WishlistStatus.ACTIVE);
        assertThat(donation.isConfirmed()).isTrue();
        assertThat(donation.getPgStatus()).isEqualTo("settlement");
        assertThat(donation.getPgPaymentId()).isEqualTo("tx-don-77");
        verify(wishlistRepository, times(1)).save(wishlist);
        verify(notificationService, times(2)).sendNotification(any(User.class), anyString(), any(Notification.NotificationType.class));
        verify(emailService, times(1)).sendDonationThankYou(anyString(), anyString(), anyString(), any());
    }

    @Test
    void handleNotification_donationSettlement_marksWishlistFunded() {
        wishlist.setTargetAmount(BigDecimal.valueOf(50000));
        when(midtransApiClient.isEnabled()).thenReturn(true);
        when(midtransApiClient.verifySignature(anyString(), anyString(), anyString(), anyString())).thenReturn(true);
        when(donationRepository.findById(1L)).thenReturn(Optional.of(donation));
        when(donationRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(donation));
        when(wishlistRepository.save(any(DonationWishlist.class))).thenReturn(wishlist);
        doNothing().when(notificationService).sendNotification(any(User.class), anyString(), any(Notification.NotificationType.class));
        doNothing().when(emailService).sendDonationThankYou(anyString(), anyString(), anyString(), any());

        midtransService.handleNotification(Map.of(
                "order_id", "DON-1", "status_code", "200", "gross_amount", "50000",
                "signature_key", "sig", "transaction_status", "settlement"));

        assertThat(wishlist.getCollectedAmount()).isEqualByComparingTo(BigDecimal.valueOf(50000));
        assertThat(wishlist.getStatus()).isEqualTo(DonationWishlist.WishlistStatus.FUNDED);
        assertThat(donation.isConfirmed()).isTrue();
    }

    @Test
    void handleNotification_donationAlreadyConfirmed_doesNotDoubleCount() {
        donation.setConfirmed(true);
        wishlist.setCollectedAmount(BigDecimal.valueOf(50000));
        when(midtransApiClient.isEnabled()).thenReturn(true);
        when(midtransApiClient.verifySignature(anyString(), anyString(), anyString(), anyString())).thenReturn(true);
        when(donationRepository.findById(1L)).thenReturn(Optional.of(donation));
        when(donationRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(donation));

        midtransService.handleNotification(Map.of(
                "order_id", "DON-1", "status_code", "200", "gross_amount", "50000",
                "signature_key", "sig", "transaction_status", "settlement"));

        assertThat(wishlist.getCollectedAmount()).isEqualByComparingTo(BigDecimal.valueOf(50000));
        verify(wishlistRepository, never()).save(any(DonationWishlist.class));
        verify(emailService, never()).sendDonationThankYou(anyString(), anyString(), anyString(), any());
    }

    @Test
    void reconcilePendingPayments_disabled_returnsEmptySummary() {
        when(midtransApiClient.isEnabled()).thenReturn(false);

        MidtransReconciliationDTO result = midtransService.reconcilePendingPayments();

        assertThat(result.ordersChecked()).isZero();
        assertThat(result.donationsChecked()).isZero();
        verify(orderRepository, never()).findByPaymentPgStatusAndOrderStatus(anyString(), any(), any(Pageable.class));
        verify(donationRepository, never()).findByPgStatusAndConfirmed(anyString(), anyBoolean(), any(Pageable.class));
    }

    @Test
    void reconcilePendingPayments_settlesPendingOrdersAndDonations() {
        Order pendingOrder = new Order();
        pendingOrder.setOrderId(7L);
        pendingOrder.setEmail("test@example.com");
        pendingOrder.setTotalAmount(BigDecimal.valueOf(100000));
        pendingOrder.setPayment(payment);
        pendingOrder.setOrderStatus(OrderStatus.PENDING_PAYMENT);

        Donation pendingDonation = new Donation();
        pendingDonation.setDonationId(9L);
        pendingDonation.setWishlist(wishlist);
        pendingDonation.setDonor(user);
        pendingDonation.setAmount(BigDecimal.valueOf(50000));
        pendingDonation.setPgStatus("PENDING");

        when(midtransApiClient.isEnabled()).thenReturn(true);
        when(orderRepository.findByPaymentPgStatusAndOrderStatus(eq("PENDING"), eq(OrderStatus.PENDING_PAYMENT), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(pendingOrder)));
        when(orderRepository.findById(7L)).thenReturn(Optional.of(pendingOrder));
        when(donationRepository.findByPgStatusAndConfirmed(eq("PENDING"), eq(false), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(pendingDonation)));
        when(donationRepository.findById(9L)).thenReturn(Optional.of(pendingDonation));
        when(donationRepository.findByIdForUpdate(9L)).thenReturn(Optional.of(pendingDonation));
        when(midtransApiClient.getTransactionStatus("7"))
                .thenReturn(Map.of("transaction_status", "settlement", "transaction_id", "tx-r-1", "status_message", "ok"));
        when(midtransApiClient.getTransactionStatus("DON-9"))
                .thenReturn(Map.of("transaction_status", "settlement", "transaction_id", "tx-r-2", "status_message", "ok"));
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        when(wishlistRepository.save(any(DonationWishlist.class))).thenReturn(wishlist);
        doNothing().when(notificationService).sendNotification(any(User.class), anyString(), any(Notification.NotificationType.class));
        doNothing().when(emailService).sendDonationThankYou(anyString(), anyString(), anyString(), any());
        when(donationRepository.save(any(Donation.class))).thenReturn(pendingDonation);

        MidtransReconciliationDTO result = midtransService.reconcilePendingPayments();

        assertThat(result.ordersChecked()).isEqualTo(1);
        assertThat(result.ordersUpdated()).isEqualTo(1);
        assertThat(result.donationsChecked()).isEqualTo(1);
        assertThat(result.donationsUpdated()).isEqualTo(1);
        assertThat(result.errors()).isZero();
        assertThat(pendingOrder.getOrderStatus()).isEqualTo(OrderStatus.ORDER_ACCEPTED);
        assertThat(payment.getPgStatus()).isEqualTo("settlement");
        assertThat(pendingDonation.isConfirmed()).isTrue();
        assertThat(pendingDonation.getPgStatus()).isEqualTo("settlement");
        verify(donationRepository, times(1)).save(pendingDonation);
    }

    @Test
    void reconcilePendingPayments_midtransError_isCountedAndContinues() {
        Order pendingOrder = new Order();
        pendingOrder.setOrderId(7L);
        pendingOrder.setEmail("test@example.com");
        pendingOrder.setTotalAmount(BigDecimal.valueOf(100000));
        pendingOrder.setPayment(payment);
        pendingOrder.setOrderStatus(OrderStatus.PENDING_PAYMENT);

        Donation pendingDonation = new Donation();
        pendingDonation.setDonationId(9L);
        pendingDonation.setWishlist(wishlist);
        pendingDonation.setDonor(user);
        pendingDonation.setAmount(BigDecimal.valueOf(50000));
        pendingDonation.setPgStatus("PENDING");

        when(midtransApiClient.isEnabled()).thenReturn(true);
        when(orderRepository.findByPaymentPgStatusAndOrderStatus(eq("PENDING"), eq(OrderStatus.PENDING_PAYMENT), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(pendingOrder)));
        when(orderRepository.findById(7L)).thenReturn(Optional.of(pendingOrder));
        when(donationRepository.findByPgStatusAndConfirmed(eq("PENDING"), eq(false), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(pendingDonation)));
        when(donationRepository.findById(9L)).thenReturn(Optional.of(pendingDonation));
        when(midtransApiClient.getTransactionStatus("7"))
                .thenThrow(new RestClientResponseException("boom", 500, "Internal Server Error", null, null, null));
        when(midtransApiClient.getTransactionStatus("DON-9"))
                .thenReturn(Map.of("transaction_status", "pending", "status_message", "ok"));

        MidtransReconciliationDTO result = midtransService.reconcilePendingPayments();

        assertThat(result.ordersChecked()).isEqualTo(1);
        assertThat(result.ordersUpdated()).isZero();
        assertThat(result.donationsChecked()).isEqualTo(1);
        assertThat(result.donationsUpdated()).isZero();
        assertThat(result.errors()).isEqualTo(1);
        assertThat(pendingOrder.getOrderStatus()).isEqualTo(OrderStatus.PENDING_PAYMENT);
    }
}
