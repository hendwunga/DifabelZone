package difabelzone.backend.service;

import difabelzone.backend.dto.response.PagedResponse;
import difabelzone.backend.dto.response.PaymentProofDTO;
import difabelzone.backend.entity.Notification;
import difabelzone.backend.entity.Order;
import difabelzone.backend.entity.OrderStatus;
import difabelzone.backend.entity.Payment;
import difabelzone.backend.entity.PaymentProof;
import difabelzone.backend.entity.ProofStatus;
import difabelzone.backend.entity.User;
import difabelzone.backend.exception.APIException;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.repository.OrderRepository;
import difabelzone.backend.repository.PaymentProofRepository;
import difabelzone.backend.repository.UserRepository;
import difabelzone.backend.service.impl.PaymentProofServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentProofServiceTest {

    @Mock
    private PaymentProofRepository proofRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private FileService fileService;
    @Mock
    private NotificationService notificationService;

    private PaymentProofServiceImpl proofService;

    private User user;
    private Order order;
    private Payment payment;
    private PaymentProof proof;

    @BeforeEach
    void setUp() {
        proofService = new PaymentProofServiceImpl(proofRepository, orderRepository, userRepository,
                fileService, notificationService);
        ReflectionTestUtils.setField(proofService, "imageOutputPath", "images/");
        ReflectionTestUtils.setField(proofService, "imageBaseUrl", "http://localhost:8088/images");

        user = new User("testuser", "test@example.com", "encoded");
        user.setUserId(1L);

        payment = new Payment("BANK_TRANSFER", null, "PENDING", "pending", "MANUAL");

        order = new Order();
        order.setOrderId(1L);
        order.setEmail("test@example.com");
        order.setTotalAmount(BigDecimal.valueOf(600000));
        order.setPayment(payment);
        order.setOrderStatus(OrderStatus.PENDING_PAYMENT);

        proof = new PaymentProof(order, "http://localhost:8088/images/payment-proofs/proof.jpg", "BCA transfer");
        proof.setProofId(1L);
    }

    @Test
    void submitProof_createsPendingProof() throws IOException {
        MultipartFile file = new MockMultipartFile("file", "proof.png", "image/png", new byte[]{1, 2, 3});
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(proofRepository.findByOrderOrderId(1L)).thenReturn(Optional.empty());
        when(fileService.uploadImage(anyString(), any())).thenReturn("proof.png");
        when(proofRepository.save(any(PaymentProof.class))).thenAnswer(inv -> {
            PaymentProof p = inv.getArgument(0);
            p.setProofId(1L);
            return p;
        });

        PaymentProofDTO dto = proofService.submitProof("test@example.com", 1L, file, "BCA transfer");

        assertThat(dto.status()).isEqualTo("PENDING");
        assertThat(dto.imageUrl()).contains("payment-proofs/proof.png");
        assertThat(dto.orderId()).isEqualTo(1L);
        verify(fileService, times(1)).uploadImage(anyString(), any());
    }

    @Test
    void submitProof_orderNotFound_throwsException() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> proofService.submitProof("test@example.com", 99L,
                new MockMultipartFile("file", "a.png", "image/png", new byte[]{1}), null))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Order");
    }

    @Test
    void submitProof_notOwner_throwsException() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> proofService.submitProof("other@example.com", 1L,
                new MockMultipartFile("file", "a.png", "image/png", new byte[]{1}), null))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("does not belong");
    }

    @Test
    void submitProof_orderNotPending_throwsException() {
        order.setOrderStatus(OrderStatus.DELIVERED);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(proofRepository.findByOrderOrderId(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> proofService.submitProof("test@example.com", 1L,
                new MockMultipartFile("file", "a.png", "image/png", new byte[]{1}), null))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("not awaiting");
    }

    @Test
    void submitProof_resubmitAfterReject_allowed() throws IOException {
        proof.setStatus(ProofStatus.REJECTED);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(proofRepository.findByOrderOrderId(1L)).thenReturn(Optional.of(proof));
        when(fileService.uploadImage(anyString(), any())).thenReturn("new.png");

        PaymentProofDTO dto = proofService.submitProof("test@example.com", 1L,
                new MockMultipartFile("file", "new.png", "image/png", new byte[]{1}), "retry");

        assertThat(dto.status()).isEqualTo("PENDING");
        assertThat(proof.getReviewNote()).isNull();
        verify(proofRepository, times(1)).save(proof);
    }

    @Test
    void approve_updatesOrderAndNotifies() {
        proof.setStatus(ProofStatus.PENDING);
        when(proofRepository.findById(1L)).thenReturn(Optional.of(proof));
        when(orderRepository.save(any(Order.class))).thenReturn(order);
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        doNothing().when(notificationService).sendNotification(any(User.class), anyString(), any(Notification.NotificationType.class));

        PaymentProofDTO dto = proofService.approve(1L, "confirmed", "admin@example.com");

        assertThat(dto.status()).isEqualTo("APPROVED");
        assertThat(dto.reviewNote()).isEqualTo("confirmed");
        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.ORDER_ACCEPTED);
        assertThat(payment.getPgStatus()).isEqualTo("APPROVED");
        verify(notificationService, times(1)).sendNotification(any(User.class), anyString(), any(Notification.NotificationType.class));
    }

    @Test
    void reject_keepsOrderPendingForRetry() {
        proof.setStatus(ProofStatus.PENDING);
        when(proofRepository.findById(1L)).thenReturn(Optional.of(proof));
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        doNothing().when(notificationService).sendNotification(any(User.class), anyString(), any(Notification.NotificationType.class));

        PaymentProofDTO dto = proofService.reject(1L, "proof unclear", "admin@example.com");

        assertThat(dto.status()).isEqualTo("REJECTED");
        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.PENDING_PAYMENT);
        assertThat(payment.getPgStatus()).isEqualTo("REJECTED");
    }

    @Test
    void approve_alreadyReviewed_throwsException() {
        proof.setStatus(ProofStatus.APPROVED);
        when(proofRepository.findById(1L)).thenReturn(Optional.of(proof));

        assertThatThrownBy(() -> proofService.approve(1L, "x", "admin@example.com"))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("pending");
    }

    @Test
    void getPendingProofs_returnsPage() {
        org.springframework.data.domain.Page<PaymentProof> page = new org.springframework.data.domain.PageImpl<>(
                List.of(proof));
        when(proofRepository.findByStatus(ProofStatus.PENDING, org.springframework.data.domain.PageRequest.of(0, 10)))
                .thenReturn(page);

        PagedResponse<PaymentProofDTO> result = proofService.getPendingProofs(0, 10);

        assertThat(result.content()).hasSize(1);
        assertThat(result.content().get(0).status()).isEqualTo("PENDING");
    }
}
