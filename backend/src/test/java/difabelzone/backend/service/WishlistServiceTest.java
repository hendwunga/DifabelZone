package difabelzone.backend.service;

import difabelzone.backend.dto.response.ProductDTO;
import difabelzone.backend.entity.Product;
import difabelzone.backend.entity.User;
import difabelzone.backend.entity.Wishlist;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.repository.ProductRepository;
import difabelzone.backend.repository.UserRepository;
import difabelzone.backend.repository.WishlistRepository;
import difabelzone.backend.service.impl.WishlistServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WishlistServiceTest {

    @Mock private WishlistRepository wishlistRepository;
    @Mock private UserRepository userRepository;
    @Mock private ProductRepository productRepository;
    @Mock private ModelMapper modelMapper;
    @Mock private ReviewService reviewService;

    @InjectMocks
    private WishlistServiceImpl wishlistService;

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(wishlistService, "imageBaseUrl", "http://localhost:8088/images");
    }

    @Test
    void getWishlistProductIds_returnsIds() {
        Long userId = 1L;
        Product p1 = new Product(); p1.setProductId(10L);
        Product p2 = new Product(); p2.setProductId(20L);
        Wishlist wishlist = new Wishlist();
        wishlist.setProducts(new ArrayList<>(List.of(p1, p2)));

        when(wishlistRepository.findByUserUserId(userId)).thenReturn(Optional.of(wishlist));

        List<Long> ids = wishlistService.getWishlistProductIds(userId);

        assertThat(ids).containsExactly(10L, 20L);
    }

    @Test
    void getWishlistProducts_returnsFullDetails() {
        Long userId = 1L;
        Product p1 = new Product();
        p1.setProductId(10L);
        p1.setProductName("Batik Tulis");
        p1.setImage("default.png");
        Wishlist wishlist = new Wishlist();
        wishlist.setProducts(new ArrayList<>(List.of(p1)));

        when(wishlistRepository.findByUserUserId(userId)).thenReturn(Optional.of(wishlist));
        when(modelMapper.map(any(Product.class), eq(ProductDTO.class))).thenAnswer(inv -> {
            ProductDTO dto = new ProductDTO();
            dto.setProductId(10L);
            dto.setProductName("Batik Tulis");
            return dto;
        });
        when(reviewService.getAverageAccessibilityScore(10L)).thenReturn(4.5);
        when(reviewService.getAverageRating(10L)).thenReturn(4.0);

        List<ProductDTO> result = wishlistService.getWishlistProducts(userId);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getProductName()).isEqualTo("Batik Tulis");
        assertThat(result.get(0).getAverageAccessibilityScore()).isEqualTo(4.5);
        assertThat(result.get(0).getAverageRating()).isEqualTo(4.0);
    }

    @Test
    void getWishlistProductIds_empty_returnsEmptyList() {
        when(wishlistRepository.findByUserUserId(1L)).thenReturn(Optional.empty());

        List<Long> ids = wishlistService.getWishlistProductIds(1L);

        assertThat(ids).isEmpty();
    }

    @Test
    void addToWishlist_success() {
        Long userId = 1L, productId = 10L;
        User user = new User(); user.setUserId(userId);
        Product product = new Product(); product.setProductId(productId);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(wishlistRepository.findByUserUserId(userId)).thenReturn(Optional.empty());
        when(wishlistRepository.save(any(Wishlist.class))).thenAnswer(inv -> inv.getArgument(0));

        wishlistService.addToWishlist(userId, productId);

        verify(wishlistRepository).save(any(Wishlist.class));
    }

    @Test
    void addToWishlist_alreadyExists_doesNotDuplicate() {
        Long userId = 1L, productId = 10L;
        User user = new User(); user.setUserId(userId);
        Product product = new Product(); product.setProductId(productId);
        Wishlist wishlist = new Wishlist();
        wishlist.setUser(user);
        wishlist.setProducts(new ArrayList<>(List.of(product)));

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(wishlistRepository.findByUserUserId(userId)).thenReturn(Optional.of(wishlist));

        wishlistService.addToWishlist(userId, productId);

        verify(wishlistRepository, never()).save(any(Wishlist.class));
    }

    @Test
    void removeFromWishlist_success() {
        Long userId = 1L, productId = 10L;
        Product product = new Product(); product.setProductId(productId);
        Wishlist wishlist = new Wishlist();
        wishlist.setProducts(new ArrayList<>(List.of(product)));

        when(wishlistRepository.findByUserUserId(userId)).thenReturn(Optional.of(wishlist));

        wishlistService.removeFromWishlist(userId, productId);

        assertThat(wishlist.getProducts()).isEmpty();
        verify(wishlistRepository).save(wishlist);
    }

    @Test
    void removeFromWishlist_notFound_throwsException() {
        when(wishlistRepository.findByUserUserId(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> wishlistService.removeFromWishlist(1L, 10L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Wishlist");
    }

    @Test
    void isInWishlist_returnsTrue() {
        Long userId = 1L, productId = 10L;
        Product product = new Product(); product.setProductId(productId);
        Wishlist wishlist = new Wishlist();
        wishlist.setProducts(new ArrayList<>(List.of(product)));

        when(wishlistRepository.findByUserUserId(userId)).thenReturn(Optional.of(wishlist));

        assertThat(wishlistService.isInWishlist(userId, productId)).isTrue();
    }

    @Test
    void isInWishlist_returnsFalse() {
        when(wishlistRepository.findByUserUserId(1L)).thenReturn(Optional.empty());

        assertThat(wishlistService.isInWishlist(1L, 10L)).isFalse();
    }
}
