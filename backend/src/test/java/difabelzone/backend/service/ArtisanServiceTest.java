package difabelzone.backend.service;

import difabelzone.backend.dto.request.UpdateArtisanProfileDTO;
import difabelzone.backend.dto.response.ArtisanDTO;
import difabelzone.backend.dto.response.PagedResponse;
import difabelzone.backend.dto.response.ProductDTO;
import difabelzone.backend.entity.AppRole;
import difabelzone.backend.entity.Product;
import difabelzone.backend.entity.Role;
import difabelzone.backend.entity.User;
import difabelzone.backend.exception.APIException;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.repository.ProductRepository;
import difabelzone.backend.repository.UserRepository;
import difabelzone.backend.service.impl.ArtisanServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ArtisanServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private FileService fileService;
    @Mock
    private ModelMapper modelMapper;
    @Mock
    private ReviewService reviewService;

    private ArtisanServiceImpl artisanService;

    private User seller;
    private Product product;

    @BeforeEach
    void setUp() {
        artisanService = new ArtisanServiceImpl(userRepository, productRepository, fileService, modelMapper, reviewService);
        ReflectionTestUtils.setField(artisanService, "imageOutputPath", "images/");
        ReflectionTestUtils.setField(artisanService, "imageBaseUrl", "http://localhost:8088/images");

        seller = new User("seller1", "seller1@example.com", "encoded");
        seller.setUserId(2L);
        seller.setRoles(Set.of(new Role(AppRole.ROLE_SELLER)));
        seller.setIsDisabilityOwned(true);
        seller.setBadgeVerifiedAt(java.time.LocalDateTime.now());
        seller.setDisabilityDescription("Wheelchair user since 2019");
        seller.setStoreName("Batik Difabel Nusantara");
        seller.setBio("Pengrajin batik tulis");
        seller.setLocation("Cirebon");

        product = new Product();
        product.setProductId(1L);
        product.setProductName("Batik Tulis");
        product.setPrice(BigDecimal.valueOf(350000));
        product.setDiscount(BigDecimal.valueOf(50000));
        product.setSpecialPrice(BigDecimal.valueOf(300000));
        product.setUser(seller);
    }

    @Test
    void getArtisans_returnsPage() {
        when(userRepository.findByRoleName(eq(AppRole.ROLE_SELLER), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(seller)));
        when(productRepository.countByUserUserId(2L)).thenReturn(6L);

        PagedResponse<ArtisanDTO> result = artisanService.getArtisans(0, 10);

        assertThat(result.content()).hasSize(1);
        assertThat(result.content().get(0).userId()).isEqualTo(2L);
        assertThat(result.content().get(0).productCount()).isEqualTo(6L);
        assertThat(result.content().get(0).isDisabilityOwned()).isTrue();
        assertThat(result.content().get(0).disabilityDescription()).isEqualTo("Wheelchair user since 2019");
    }

    @Test
    void getArtisan_notFound_throwsException() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> artisanService.getArtisan(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("User");
    }

    @Test
    void getArtisanProducts_returnsPage() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(seller));
        when(productRepository.findByUserUserId(eq(2L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(product)));
        when(modelMapper.map(any(Product.class), eq(ProductDTO.class))).thenAnswer(inv -> {
            ProductDTO dto = new ProductDTO();
            dto.setProductId(1L);
            dto.setProductName("Batik Tulis");
            return dto;
        });

        PagedResponse<ProductDTO> result = artisanService.getArtisanProducts(2L, 0, 10);

        assertThat(result.content()).hasSize(1);
        assertThat(result.content().get(0).getProductId()).isEqualTo(1L);
        assertThat(result.content().get(0).getSellerName()).isEqualTo("seller1");
    }

    @Test
    void updateProfile_asSeller_updatesFields() {
        when(userRepository.findByEmail("seller1@example.com")).thenReturn(Optional.of(seller));
        when(productRepository.countByUserUserId(2L)).thenReturn(6L);

        ArtisanDTO dto = artisanService.updateProfile("seller1@example.com",
                new UpdateArtisanProfileDTO("Batik Baru", "Bio baru", "Yogyakarta"));

        assertThat(dto.storeName()).isEqualTo("Batik Baru");
        assertThat(dto.bio()).isEqualTo("Bio baru");
        assertThat(dto.location()).isEqualTo("Yogyakarta");
        verify(userRepository, times(1)).save(seller);
    }

    @Test
    void updateProfile_notSeller_throwsException() {
        User user = new User("user1", "user1@example.com", "encoded");
        user.setUserId(1L);
        user.setRoles(Set.of(new Role(AppRole.ROLE_USER)));
        when(userRepository.findByEmail("user1@example.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> artisanService.updateProfile("user1@example.com",
                new UpdateArtisanProfileDTO("X", null, null)))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("Only sellers");
    }

    @Test
    void updateProfilePicture_uploadsAndSetsUrl() throws IOException {
        when(userRepository.findByEmail("seller1@example.com")).thenReturn(Optional.of(seller));
        when(fileService.uploadImage(anyString(), any())).thenReturn("pic.png");
        when(productRepository.countByUserUserId(2L)).thenReturn(6L);

        MultipartFile file = new MockMultipartFile("file", "pic.png", "image/png", new byte[]{1});
        ArtisanDTO dto = artisanService.updateProfilePicture("seller1@example.com", file);

        assertThat(dto.profilePicture()).isEqualTo("http://localhost:8088/images/artisan-profiles/pic.png");
    }
}
