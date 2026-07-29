package difabelzone.backend.service.impl;

import difabelzone.backend.dto.request.CreateDonationWishlistRequest;
import difabelzone.backend.dto.request.DonateRequest;
import difabelzone.backend.dto.response.DonationDTO;
import difabelzone.backend.dto.response.DonationWishlistDTO;
import difabelzone.backend.dto.response.PagedResponse;
import difabelzone.backend.entity.*;
import difabelzone.backend.exception.APIException;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.repository.DonationRepository;
import difabelzone.backend.repository.DonationWishlistRepository;
import difabelzone.backend.repository.UserRepository;
import difabelzone.backend.service.DonationWishlistService;
import difabelzone.backend.service.NotificationService;
import difabelzone.backend.service.EmailService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class DonationWishlistServiceImpl implements DonationWishlistService {

    private final DonationWishlistRepository wishlistRepository;
    private final DonationRepository donationRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final EmailService emailService;

    public DonationWishlistServiceImpl(DonationWishlistRepository wishlistRepository,
                                       DonationRepository donationRepository,
                                       UserRepository userRepository,
                                       NotificationService notificationService,
                                       EmailService emailService) {
        this.wishlistRepository = wishlistRepository;
        this.donationRepository = donationRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.emailService = emailService;
    }

    @Override
    @Transactional
    public DonationWishlistDTO createWishlist(Long userId, CreateDonationWishlistRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "userId", userId));

        DonationWishlist wishlist = new DonationWishlist();
        wishlist.setUser(user);
        wishlist.setTitle(request.title());
        wishlist.setStory(request.story());
        wishlist.setTargetAmount(request.targetAmount());
        wishlist.setCollectedAmount(BigDecimal.ZERO);
        wishlist.setStatus(DonationWishlist.WishlistStatus.ACTIVE);

        DonationWishlist saved = wishlistRepository.save(wishlist);
        return toDTO(saved);
    }

    @Override
    public PagedResponse<DonationWishlistDTO> getAllWishlists(int page, int size, String sortBy, String sortOrder, String status) {
        Sort sort = sortOrder.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<DonationWishlist> wishlistPage;
        if (status != null && !status.isEmpty()) {
            wishlistPage = wishlistRepository.findByStatus(
                    DonationWishlist.WishlistStatus.valueOf(status.toUpperCase()), pageable);
        } else {
            wishlistPage = wishlistRepository.findAll(pageable);
        }

        List<DonationWishlistDTO> content = wishlistPage.getContent().stream()
                .map(this::toDTO)
                .toList();

        return new PagedResponse<>(content, wishlistPage.getNumber(), wishlistPage.getSize(),
                wishlistPage.getTotalElements(), wishlistPage.getTotalPages(), wishlistPage.isLast());
    }

    @Override
    public DonationWishlistDTO getWishlistById(Long wishlistId) {
        DonationWishlist wishlist = wishlistRepository.findById(wishlistId)
                .orElseThrow(() -> new ResourceNotFoundException("DonationWishlist", "wishlistId", wishlistId));
        return toDTO(wishlist);
    }

    @Override
    public List<DonationWishlistDTO> getUserWishlists(Long userId) {
        return wishlistRepository.findByUserUserId(userId).stream()
                .map(this::toDTO)
                .toList();
    }

    @Override
    @Transactional
    public DonationWishlistDTO updateWishlist(Long wishlistId, Long userId, CreateDonationWishlistRequest request) {
        DonationWishlist wishlist = wishlistRepository.findById(wishlistId)
                .orElseThrow(() -> new ResourceNotFoundException("DonationWishlist", "wishlistId", wishlistId));

        if (!wishlist.getUser().getUserId().equals(userId)) {
            throw new APIException("You can only update your own wishlist");
        }

        if (wishlist.getStatus() != DonationWishlist.WishlistStatus.ACTIVE) {
            throw new APIException("Cannot update a non-active wishlist");
        }

        wishlist.setTitle(request.title());
        wishlist.setStory(request.story());
        wishlist.setTargetAmount(request.targetAmount());

        DonationWishlist saved = wishlistRepository.save(wishlist);
        return toDTO(saved);
    }

    @Override
    @Transactional
    public void deleteWishlist(Long wishlistId, Long userId) {
        DonationWishlist wishlist = wishlistRepository.findById(wishlistId)
                .orElseThrow(() -> new ResourceNotFoundException("DonationWishlist", "wishlistId", wishlistId));

        if (!wishlist.getUser().getUserId().equals(userId)) {
            throw new APIException("You can only delete your own wishlist");
        }

        wishlistRepository.delete(wishlist);
    }

    @Override
    @Transactional
    public DonationDTO donate(Long wishlistId, Long donorId, DonateRequest request) {
        DonationWishlist wishlist = wishlistRepository.findById(wishlistId)
                .orElseThrow(() -> new ResourceNotFoundException("DonationWishlist", "wishlistId", wishlistId));

        if (wishlist.getStatus() != DonationWishlist.WishlistStatus.ACTIVE) {
            throw new APIException("This wishlist is no longer accepting donations");
        }

        User donor = userRepository.findById(donorId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "donorId", donorId));

        if (donor.getUserId().equals(wishlist.getUser().getUserId())) {
            throw new APIException("You cannot donate to your own wishlist");
        }

        Donation donation = new Donation();
        donation.setWishlist(wishlist);
        donation.setDonor(donor);
        donation.setAmount(request.amount());
        donation.setMessage(request.message());

        Donation saved = donationRepository.save(donation);

        BigDecimal newTotal = wishlist.getCollectedAmount().add(request.amount());
        wishlist.setCollectedAmount(newTotal);

        if (newTotal.compareTo(wishlist.getTargetAmount()) >= 0) {
            wishlist.setStatus(DonationWishlist.WishlistStatus.FUNDED);
        }

        wishlistRepository.save(wishlist);

        notificationService.sendNotification(wishlist.getUser(),
                "You received a donation of Rp" + request.amount() + " for \"" + wishlist.getTitle() + "\" from " + donor.getUserName(),
                Notification.NotificationType.SYSTEM);

        emailService.sendDonationThankYou(donor.getEmail(), donor.getUserName(),
                wishlist.getTitle(), request.amount());

        return new DonationDTO(
                saved.getDonationId(),
                wishlistId,
                donorId,
                donor.getUserName(),
                request.amount(),
                request.message(),
                saved.getDonatedAt()
        );
    }

    @Override
    public PagedResponse<DonationDTO> getDonationsForWishlist(Long wishlistId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "donatedAt"));
        List<Donation> all = donationRepository.findByWishlistWishlistIdOrderByDonatedAtDesc(wishlistId);

        int start = page * size;
        int end = Math.min(start + size, all.size());
        List<Donation> pageContent = start < all.size() ? all.subList(start, end) : List.of();

        List<DonationDTO> content = pageContent.stream()
                .map(d -> new DonationDTO(
                        d.getDonationId(),
                        wishlistId,
                        d.getDonor().getUserId(),
                        d.getDonor().getUserName(),
                        d.getAmount(),
                        d.getMessage(),
                        d.getDonatedAt()
                )).toList();

        int totalPages = (int) Math.ceil((double) all.size() / size);
        return new PagedResponse<>(content, page, size, all.size(), totalPages, page >= totalPages - 1);
    }

    @Override
    public List<DonationDTO> getUserDonations(Long donorId) {
        return donationRepository.findByDonorUserIdOrderByDonatedAtDesc(donorId).stream()
                .map(d -> new DonationDTO(
                        d.getDonationId(),
                        d.getWishlist().getWishlistId(),
                        donorId,
                        d.getDonor().getUserName(),
                        d.getAmount(),
                        d.getMessage(),
                        d.getDonatedAt()
                )).toList();
    }

    @Override
    @Transactional
    public void closeWishlist(Long wishlistId, Long userId) {
        DonationWishlist wishlist = wishlistRepository.findById(wishlistId)
                .orElseThrow(() -> new ResourceNotFoundException("DonationWishlist", "wishlistId", wishlistId));

        if (!wishlist.getUser().getUserId().equals(userId)) {
            throw new APIException("You can only close your own wishlist");
        }

        wishlist.setStatus(DonationWishlist.WishlistStatus.CLOSED);
        wishlistRepository.save(wishlist);
    }

    private DonationWishlistDTO toDTO(DonationWishlist w) {
        double progress = w.getTargetAmount().compareTo(BigDecimal.ZERO) > 0
                ? w.getCollectedAmount().divide(w.getTargetAmount(), 4, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100)).doubleValue()
                : 0.0;

        return new DonationWishlistDTO(
                w.getWishlistId(),
                w.getUser().getUserId(),
                w.getUser().getUserName(),
                w.getTitle(),
                w.getStory(),
                w.getImage(),
                w.getTargetAmount(),
                w.getCollectedAmount(),
                Math.min(progress, 100.0),
                w.getStatus().name(),
                w.getCreatedAt()
        );
    }
}
