package difabelzone.backend.service.impl;

import difabelzone.backend.dto.response.PagedResponse;
import difabelzone.backend.dto.response.PaymentProofDTO;
import difabelzone.backend.entity.Notification;
import difabelzone.backend.entity.Order;
import difabelzone.backend.entity.OrderStatus;
import difabelzone.backend.entity.Payment;
import difabelzone.backend.entity.PaymentProof;
import difabelzone.backend.entity.ProofStatus;
import difabelzone.backend.exception.APIException;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.repository.OrderRepository;
import difabelzone.backend.repository.PaymentProofRepository;
import difabelzone.backend.repository.UserRepository;
import difabelzone.backend.service.FileService;
import difabelzone.backend.service.NotificationService;
import difabelzone.backend.service.PaymentProofService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;

@Service
public class PaymentProofServiceImpl implements PaymentProofService {

     private static final Logger log = LoggerFactory.getLogger(PaymentProofServiceImpl.class);

     private final PaymentProofRepository proofRepository;
     private final OrderRepository orderRepository;
     private final UserRepository userRepository;
     private final FileService fileService;
     private final NotificationService notificationService;

     @Value("${spring.application.file.images.photos-output-path}")
     private String imageOutputPath;

     @Value("${spring.application.image.base.url}")
     private String imageBaseUrl;

     public PaymentProofServiceImpl(PaymentProofRepository proofRepository, OrderRepository orderRepository,
                                    UserRepository userRepository, FileService fileService,
                                    NotificationService notificationService) {
          this.proofRepository = proofRepository;
          this.orderRepository = orderRepository;
          this.userRepository = userRepository;
          this.fileService = fileService;
          this.notificationService = notificationService;
     }

     @Override
     @Transactional
     public PaymentProofDTO submitProof(String email, Long orderId, MultipartFile file, String notes) throws IOException {
          Order order = orderRepository.findById(orderId)
                  .orElseThrow(() -> new ResourceNotFoundException("Order", "orderId", orderId));

          if (order.getEmail() != null && !order.getEmail().equalsIgnoreCase(email)) {
               throw new APIException("Order does not belong to the current user");
          }

          PaymentProof existing = proofRepository.findByOrderOrderId(orderId).orElse(null);
          boolean canUpload = order.getOrderStatus() == OrderStatus.PENDING_PAYMENT
                  || (existing != null && existing.getStatus() == ProofStatus.REJECTED);
          if (!canUpload) {
               throw new APIException("This order is not awaiting payment verification");
          }

          String fileName = fileService.uploadImage(imageOutputPath + "payment-proofs", file);
          String imageUrl = imageBaseUrl.endsWith("/") ? imageBaseUrl + "payment-proofs/" + fileName
                  : imageBaseUrl + "/payment-proofs/" + fileName;

          PaymentProof proof;
          if (existing != null && existing.getStatus() == ProofStatus.REJECTED) {
               proof = existing;
               proof.setImageUrl(imageUrl);
               proof.setNotes(notes);
               proof.setStatus(ProofStatus.PENDING);
               proof.setSubmittedAt(LocalDateTime.now());
               proof.setReviewedAt(null);
               proof.setReviewNote(null);
          } else {
               proof = new PaymentProof(order, imageUrl, notes);
          }
          proofRepository.save(proof);

          log.info("Payment proof uploaded for order {} by {}: {}", orderId, email, imageUrl);
          return toDTO(proof);
     }

     @Override
     public PaymentProofDTO getProofByOrder(String email, Long orderId) {
          PaymentProof proof = proofRepository.findByOrderOrderId(orderId)
                  .orElseThrow(() -> new ResourceNotFoundException("PaymentProof", "orderId", orderId));
          if (proof.getOrder().getEmail() != null && !proof.getOrder().getEmail().equalsIgnoreCase(email)) {
               throw new APIException("Order does not belong to the current user");
          }
          return toDTO(proof);
     }

     @Override
     public PagedResponse<PaymentProofDTO> getAllProofs(int page, int size) {
          Pageable pageable = PageRequest.of(page, size);
          Page<PaymentProof> proofs = proofRepository.findAll(pageable);
          return toPaged(proofs);
     }

     @Override
     public PagedResponse<PaymentProofDTO> getPendingProofs(int page, int size) {
          Pageable pageable = PageRequest.of(page, size);
          Page<PaymentProof> proofs = proofRepository.findByStatus(ProofStatus.PENDING, pageable);
          return toPaged(proofs);
     }

     @Override
     @Transactional
     public PaymentProofDTO approve(Long proofId, String reviewNote, String adminEmail) {
          PaymentProof proof = findPending(proofId);
          proof.setStatus(ProofStatus.APPROVED);
          proof.setReviewNote(reviewNote);
          proof.setReviewedAt(LocalDateTime.now());

          Order order = proof.getOrder();
          order.setOrderStatus(OrderStatus.ORDER_ACCEPTED);
          Payment payment = order.getPayment();
          if (payment != null) {
               payment.setPgStatus("APPROVED");
               payment.setPgResponseMessage(reviewNote != null ? reviewNote : "Payment verified");
          }
          orderRepository.save(order);
          proofRepository.save(proof);

          log.info("Payment proof {} approved by {}", proofId, adminEmail);
          notifyUser(order, "Payment for order #" + order.getOrderId() + " has been verified. Your order is accepted!");
          return toDTO(proof);
     }

     @Override
     @Transactional
     public PaymentProofDTO reject(Long proofId, String reviewNote, String adminEmail) {
          PaymentProof proof = findPending(proofId);
          proof.setStatus(ProofStatus.REJECTED);
          proof.setReviewNote(reviewNote);
          proof.setReviewedAt(LocalDateTime.now());

          Order order = proof.getOrder();
          Payment payment = order.getPayment();
          if (payment != null) {
               payment.setPgStatus("REJECTED");
               payment.setPgResponseMessage(reviewNote != null ? reviewNote : "Payment proof rejected");
          }
          orderRepository.save(order);
          proofRepository.save(proof);

          log.info("Payment proof {} rejected by {}", proofId, adminEmail);
          notifyUser(order, "Payment proof for order #" + order.getOrderId()
                  + " was rejected. Please upload a valid transfer proof to retry.");
          return toDTO(proof);
     }

     private PaymentProof findPending(Long proofId) {
          PaymentProof proof = proofRepository.findById(proofId)
                  .orElseThrow(() -> new ResourceNotFoundException("PaymentProof", "proofId", proofId));
          if (proof.getStatus() != ProofStatus.PENDING) {
               throw new APIException("Only pending proofs can be verified");
          }
          return proof;
     }

     private void notifyUser(Order order, String message) {
          userRepository.findByEmail(order.getEmail()).ifPresent(user ->
                  notificationService.sendNotification(user, message, Notification.NotificationType.ORDER));
     }

     private PagedResponse<PaymentProofDTO> toPaged(Page<PaymentProof> proofs) {
          return new PagedResponse<>(
                  proofs.getContent().stream().map(this::toDTO).toList(),
                  proofs.getNumber(), proofs.getSize(),
                  proofs.getTotalElements(), proofs.getTotalPages(), proofs.isLast());
     }

     private PaymentProofDTO toDTO(PaymentProof proof) {
          return new PaymentProofDTO(
                  proof.getProofId(),
                  proof.getOrder().getOrderId(),
                  proof.getImageUrl(),
                  proof.getNotes(),
                  proof.getSubmittedAt(),
                  proof.getStatus().name(),
                  proof.getReviewNote(),
                  proof.getReviewedAt()
          );
     }
}
