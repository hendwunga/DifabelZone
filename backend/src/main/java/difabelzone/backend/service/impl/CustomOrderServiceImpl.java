package difabelzone.backend.service.impl;

import difabelzone.backend.dto.request.CreateCustomOrderRequest;
import difabelzone.backend.dto.request.CustomOrderQuoteRequest;
import difabelzone.backend.dto.request.CustomOrderStatusRequest;
import difabelzone.backend.dto.response.CustomOrderDTO;
import difabelzone.backend.dto.response.CustomOrderStatusHistoryDTO;
import difabelzone.backend.dto.response.PagedResponse;
import difabelzone.backend.entity.*;
import difabelzone.backend.exception.APIException;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.repository.CustomOrderRepository;
import difabelzone.backend.repository.CustomOrderStatusHistoryRepository;
import difabelzone.backend.repository.ProductRepository;
import difabelzone.backend.repository.UserRepository;
import difabelzone.backend.service.CustomOrderService;
import difabelzone.backend.service.NotificationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CustomOrderServiceImpl implements CustomOrderService {

    private final CustomOrderRepository customOrderRepository;
    private final CustomOrderStatusHistoryRepository statusHistoryRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final NotificationService notificationService;

    public CustomOrderServiceImpl(CustomOrderRepository customOrderRepository,
                                  CustomOrderStatusHistoryRepository statusHistoryRepository,
                                  UserRepository userRepository,
                                  ProductRepository productRepository,
                                  NotificationService notificationService) {
        this.customOrderRepository = customOrderRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.notificationService = notificationService;
    }

    @Override
    @Transactional
    public CustomOrderDTO createCustomOrder(Long customerId, CreateCustomOrderRequest request) {
        User customer = userRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "customerId", customerId));

        CustomOrder customOrder = new CustomOrder();
        customOrder.setCustomer(customer);
        customOrder.setTitle(request.title());
        customOrder.setDescription(request.description());
        customOrder.setSize(request.size());
        customOrder.setQuantity(request.quantity());
        customOrder.setBudgetMax(request.budgetMax());
        customOrder.setReferenceImage(request.referenceImage());
        customOrder.setEstimatedDeliveryDate(request.estimatedDeliveryDate());
        customOrder.setStatus(CustomOrderStatus.PENDING);

        if (request.productId() != null) {
            Product product = productRepository.findById(request.productId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", request.productId()));
            customOrder.setProduct(product);
        }

        CustomOrder saved = customOrderRepository.save(customOrder);
        recordStatus(saved, CustomOrderStatus.PENDING, "Custom order submitted");

        return toDTO(saved);
    }

    @Override
    public PagedResponse<CustomOrderDTO> getAllCustomOrders(int page, int size, String sortBy, String sortOrder, String status) {
        Sort sort = sortOrder.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<CustomOrder> orderPage;
        if (status != null && !status.isEmpty()) {
            orderPage = customOrderRepository.findByStatus(
                    CustomOrderStatus.valueOf(status.toUpperCase()), pageable);
        } else {
            orderPage = customOrderRepository.findAll(pageable);
        }

        List<CustomOrderDTO> content = orderPage.getContent().stream()
                .map(this::toDTO)
                .toList();

        return new PagedResponse<>(content, orderPage.getNumber(), orderPage.getSize(),
                orderPage.getTotalElements(), orderPage.getTotalPages(), orderPage.isLast());
    }

    @Override
    public CustomOrderDTO getCustomOrderById(Long customOrderId) {
        CustomOrder customOrder = findOrder(customOrderId);
        return toDTO(customOrder);
    }

    @Override
    public List<CustomOrderDTO> getUserCustomOrders(Long customerId) {
        return customOrderRepository.findByCustomerUserId(customerId).stream()
                .map(this::toDTO)
                .toList();
    }

    @Override
    @Transactional
    public CustomOrderDTO updateCustomOrder(Long customOrderId, Long customerId, CreateCustomOrderRequest request) {
        CustomOrder customOrder = findOrder(customOrderId);

        if (!customOrder.getCustomer().getUserId().equals(customerId)) {
            throw new APIException("You can only update your own custom order");
        }

        if (customOrder.getStatus() != CustomOrderStatus.PENDING) {
            throw new APIException("Custom order can only be updated while it is PENDING");
        }

        customOrder.setTitle(request.title());
        customOrder.setDescription(request.description());
        customOrder.setSize(request.size());
        customOrder.setQuantity(request.quantity());
        customOrder.setBudgetMax(request.budgetMax());
        customOrder.setReferenceImage(request.referenceImage());
        customOrder.setEstimatedDeliveryDate(request.estimatedDeliveryDate());

        if (request.productId() != null) {
            Product product = productRepository.findById(request.productId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", request.productId()));
            customOrder.setProduct(product);
        } else {
            customOrder.setProduct(null);
        }

        CustomOrder saved = customOrderRepository.save(customOrder);
        return toDTO(saved);
    }

    @Override
    @Transactional
    public void cancelCustomOrder(Long customOrderId, Long customerId) {
        CustomOrder customOrder = findOrder(customOrderId);

        if (!customOrder.getCustomer().getUserId().equals(customerId)) {
            throw new APIException("You can only cancel your own custom order");
        }

        if (customOrder.getStatus() == CustomOrderStatus.COMPLETED
                || customOrder.getStatus() == CustomOrderStatus.CANCELLED
                || customOrder.getStatus() == CustomOrderStatus.REJECTED) {
            throw new APIException("Custom order cannot be cancelled in its current state");
        }

        customOrder.setStatus(CustomOrderStatus.CANCELLED);
        customOrderRepository.save(customOrder);
        recordStatus(customOrder, CustomOrderStatus.CANCELLED, "Cancelled by customer");
    }

    @Override
    @Transactional
    public CustomOrderDTO acceptQuote(Long customOrderId, Long customerId) {
        CustomOrder customOrder = findOrder(customOrderId);

        if (!customOrder.getCustomer().getUserId().equals(customerId)) {
            throw new APIException("You can only accept the quote of your own custom order");
        }

        if (customOrder.getStatus() != CustomOrderStatus.QUOTED) {
            throw new APIException("Quote can only be accepted when the status is QUOTED");
        }

        customOrder.setStatus(CustomOrderStatus.ACCEPTED);
        CustomOrder saved = customOrderRepository.save(customOrder);
        recordStatus(saved, CustomOrderStatus.ACCEPTED, "Customer accepted the quote");

        return toDTO(saved);
    }

    @Override
    @Transactional
    public CustomOrderDTO quoteCustomOrder(Long customOrderId, CustomOrderQuoteRequest request) {
        CustomOrder customOrder = findOrder(customOrderId);

        if (customOrder.getStatus() != CustomOrderStatus.PENDING) {
            throw new APIException("Only PENDING custom orders can be quoted");
        }

        customOrder.setQuotedPrice(request.quotedPrice());
        customOrder.setQuoteNote(request.quoteNote());
        customOrder.setStatus(CustomOrderStatus.QUOTED);
        CustomOrder saved = customOrderRepository.save(customOrder);
        recordStatus(saved, CustomOrderStatus.QUOTED, request.quoteNote());

        notificationService.sendNotification(customOrder.getCustomer(),
                "Your custom order \"" + customOrder.getTitle() + "\" has been quoted at Rp" + request.quotedPrice(),
                Notification.NotificationType.ORDER);

        return toDTO(saved);
    }

    @Override
    @Transactional
    public CustomOrderDTO rejectCustomOrder(Long customOrderId, String reason) {
        CustomOrder customOrder = findOrder(customOrderId);

        if (customOrder.getStatus() != CustomOrderStatus.PENDING) {
            throw new APIException("Only PENDING custom orders can be rejected");
        }

        customOrder.setStatus(CustomOrderStatus.REJECTED);
        CustomOrder saved = customOrderRepository.save(customOrder);
        recordStatus(saved, CustomOrderStatus.REJECTED, reason);

        notificationService.sendNotification(customOrder.getCustomer(),
                "Your custom order \"" + customOrder.getTitle() + "\" was rejected"
                        + (reason != null ? ": " + reason : ""),
                Notification.NotificationType.SYSTEM);

        return toDTO(saved);
    }

    @Override
    @Transactional
    public CustomOrderDTO updateCustomOrderStatus(Long customOrderId, CustomOrderStatusRequest request) {
        CustomOrder customOrder = findOrder(customOrderId);
        CustomOrderStatus target = CustomOrderStatus.valueOf(request.status());

        if (target == CustomOrderStatus.IN_PRODUCTION) {
            if (customOrder.getStatus() != CustomOrderStatus.ACCEPTED) {
                throw new APIException("Custom order must be ACCEPTED before starting production");
            }
        } else if (target == CustomOrderStatus.COMPLETED) {
            if (customOrder.getStatus() != CustomOrderStatus.IN_PRODUCTION) {
                throw new APIException("Custom order must be IN_PRODUCTION before completion");
            }
        } else {
            throw new APIException("Invalid status transition to " + target);
        }

        customOrder.setStatus(target);
        CustomOrder saved = customOrderRepository.save(customOrder);
        recordStatus(saved, target, request.note());

        notificationService.sendNotification(customOrder.getCustomer(),
                "Your custom order \"" + customOrder.getTitle() + "\" is now " + target.getDisplayName(),
                Notification.NotificationType.ORDER);

        return toDTO(saved);
    }

    @Override
    public List<CustomOrderStatusHistoryDTO> getStatusHistory(Long customOrderId) {
        findOrder(customOrderId);
        return statusHistoryRepository.findByCustomOrderCustomOrderIdOrderByCreatedAtAsc(customOrderId).stream()
                .map(h -> new CustomOrderStatusHistoryDTO(
                        h.getId(),
                        h.getStatus().name(),
                        h.getNote(),
                        h.getCreatedAt()))
                .toList();
    }

    private CustomOrder findOrder(Long customOrderId) {
        return customOrderRepository.findById(customOrderId)
                .orElseThrow(() -> new ResourceNotFoundException("CustomOrder", "customOrderId", customOrderId));
    }

    private void recordStatus(CustomOrder customOrder, CustomOrderStatus status, String note) {
        CustomOrderStatusHistory history = new CustomOrderStatusHistory();
        history.setCustomOrder(customOrder);
        history.setStatus(status);
        history.setNote(note);
        statusHistoryRepository.save(history);
    }

    private CustomOrderDTO toDTO(CustomOrder c) {
        List<CustomOrderStatusHistoryDTO> history = statusHistoryRepository
                .findByCustomOrderCustomOrderIdOrderByCreatedAtAsc(c.getCustomOrderId()).stream()
                .map(h -> new CustomOrderStatusHistoryDTO(
                        h.getId(),
                        h.getStatus().name(),
                        h.getNote(),
                        h.getCreatedAt()))
                .toList();

        return new CustomOrderDTO(
                c.getCustomOrderId(),
                c.getCustomer().getUserId(),
                c.getCustomer().getUserName(),
                c.getProduct() != null ? c.getProduct().getProductId() : null,
                c.getProduct() != null ? c.getProduct().getProductName() : null,
                c.getTitle(),
                c.getDescription(),
                c.getSize(),
                c.getQuantity(),
                c.getBudgetMax(),
                c.getReferenceImage(),
                c.getEstimatedDeliveryDate(),
                c.getQuotedPrice(),
                c.getQuoteNote(),
                c.getStatus().name(),
                c.getCreatedAt(),
                history
        );
    }
}
