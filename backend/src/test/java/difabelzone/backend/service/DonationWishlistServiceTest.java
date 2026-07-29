package difabelzone.backend.service;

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
import difabelzone.backend.service.impl.DonationWishlistServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DonationWishlistServiceTest {

    @Mock
    private DonationWishlistRepository wishlistRepository;

    @Mock
    private DonationRepository donationRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private NotificationService notificationService;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private DonationWishlistServiceImpl wishlistService;

    private User user;
    private User donor;
    private DonationWishlist wishlist;
    private CreateDonationWishlistRequest createRequest;
    private CreateDonationWishlistRequest updateRequest;
    private DonateRequest donateRequest;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setUserId(1L);
        user.setUserName("testuser");

        donor = new User();
        donor.setUserId(2L);
        donor.setUserName("donoruser");
        donor.setEmail("donor@example.com");

        wishlist = new DonationWishlist();
        wishlist.setWishlistId(1L);
        wishlist.setUser(user);
        wishlist.setTitle("Test Wishlist");
        wishlist.setStory("This is a test wishlist story for testing purposes");
        wishlist.setTargetAmount(BigDecimal.valueOf(1000000));
        wishlist.setCollectedAmount(BigDecimal.ZERO);
        wishlist.setStatus(DonationWishlist.WishlistStatus.ACTIVE);
        wishlist.setCreatedAt(LocalDateTime.now());

        createRequest = new CreateDonationWishlistRequest(
                "Test Wishlist",
                "This is a test wishlist story for testing purposes",
                BigDecimal.valueOf(1000000));

        updateRequest = new CreateDonationWishlistRequest(
                "Updated Wishlist Title",
                "This is an updated story for testing purposes yay",
                BigDecimal.valueOf(2000000));

        donateRequest = new DonateRequest(
                BigDecimal.valueOf(50000),
                "Great initiative!");
    }

    @Test
    void createWishlist_success() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(wishlistRepository.save(any(DonationWishlist.class))).thenAnswer(invocation -> {
            DonationWishlist w = invocation.getArgument(0);
            w.setWishlistId(1L);
            w.setCreatedAt(LocalDateTime.now());
            return w;
        });

        DonationWishlistDTO result = wishlistService.createWishlist(1L, createRequest);

        assertThat(result).isNotNull();
        assertThat(result.wishlistId()).isEqualTo(1L);
        assertThat(result.title()).isEqualTo("Test Wishlist");
        verify(wishlistRepository, times(1)).save(any(DonationWishlist.class));
    }

    @Test
    void createWishlist_userNotFound_throwsException() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> wishlistService.createWishlist(99L, createRequest))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("User");
    }

    @Test
    void getWishlistById_success() {
        when(wishlistRepository.findById(1L)).thenReturn(Optional.of(wishlist));

        DonationWishlistDTO result = wishlistService.getWishlistById(1L);

        assertThat(result).isNotNull();
        assertThat(result.wishlistId()).isEqualTo(1L);
        assertThat(result.title()).isEqualTo("Test Wishlist");
    }

    @Test
    void getWishlistById_notFound_throwsException() {
        when(wishlistRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> wishlistService.getWishlistById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("DonationWishlist");
    }

    @Test
    void getAllWishlists_returnsPagedResponse() {
        Page<DonationWishlist> wishlistPage = new PageImpl<>(
                List.of(wishlist), PageRequest.of(0, 10), 1);
        when(wishlistRepository.findAll(any(Pageable.class))).thenReturn(wishlistPage);

        PagedResponse<DonationWishlistDTO> result = wishlistService.getAllWishlists(0, 10, "createdAt", "desc", null);

        assertThat(result).isNotNull();
        assertThat(result.content()).hasSize(1);
        assertThat(result.totalElements()).isEqualTo(1);
        assertThat(result.page()).isZero();
    }

    @Test
    void donate_success() {
        when(wishlistRepository.findById(1L)).thenReturn(Optional.of(wishlist));
        when(userRepository.findById(2L)).thenReturn(Optional.of(donor));
        when(donationRepository.save(any(Donation.class))).thenAnswer(invocation -> {
            Donation d = invocation.getArgument(0);
            d.setDonationId(1L);
            d.setDonatedAt(LocalDateTime.now());
            return d;
        });
        when(wishlistRepository.save(any(DonationWishlist.class))).thenReturn(wishlist);
        doNothing().when(notificationService).sendNotification(any(), any(), any());

        DonationDTO result = wishlistService.donate(1L, 2L, donateRequest);

        assertThat(result).isNotNull();
        assertThat(result.donationId()).isEqualTo(1L);
        assertThat(result.amount()).isEqualByComparingTo(BigDecimal.valueOf(50000));
        verify(donationRepository, times(1)).save(any(Donation.class));
        verify(notificationService, times(1)).sendNotification(any(), any(), any());
        verify(emailService, times(1)).sendDonationThankYou(anyString(), anyString(), anyString(), any());
    }

    @Test
    void donate_inactiveWishlist_throwsException() {
        wishlist.setStatus(DonationWishlist.WishlistStatus.CLOSED);
        when(wishlistRepository.findById(1L)).thenReturn(Optional.of(wishlist));

        assertThatThrownBy(() -> wishlistService.donate(1L, 2L, donateRequest))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("no longer accepting");
    }

    @Test
    void donate_selfDonation_throwsException() {
        when(wishlistRepository.findById(1L)).thenReturn(Optional.of(wishlist));
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> wishlistService.donate(1L, 1L, donateRequest))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("cannot donate to your own");
    }

    @Test
    void updateWishlist_success() {
        when(wishlistRepository.findById(1L)).thenReturn(Optional.of(wishlist));
        when(wishlistRepository.save(any(DonationWishlist.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DonationWishlistDTO result = wishlistService.updateWishlist(1L, 1L, updateRequest);

        assertThat(result).isNotNull();
        assertThat(result.title()).isEqualTo("Updated Wishlist Title");
        verify(wishlistRepository, times(1)).save(any(DonationWishlist.class));
    }

    @Test
    void updateWishlist_notOwner_throwsException() {
        when(wishlistRepository.findById(1L)).thenReturn(Optional.of(wishlist));

        assertThatThrownBy(() -> wishlistService.updateWishlist(1L, 2L, createRequest))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("You can only update your own");
    }
}
