package difabelzone.backend.service;

import difabelzone.backend.dto.response.ProductDTO;
import difabelzone.backend.dto.response.SearchHistoryDTO;
import difabelzone.backend.entity.AccessibilityAttribute;
import difabelzone.backend.entity.Product;
import difabelzone.backend.entity.ProductView;
import difabelzone.backend.entity.SearchHistory;
import difabelzone.backend.entity.User;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.repository.ProductRepository;
import difabelzone.backend.repository.ProductViewRepository;
import difabelzone.backend.repository.SearchHistoryRepository;
import difabelzone.backend.repository.UserRepository;
import difabelzone.backend.service.impl.HistoryServiceImpl;
import difabelzone.backend.service.impl.ProductDTOMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HistoryServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private SearchHistoryRepository searchHistoryRepository;
    @Mock private ProductViewRepository productViewRepository;
    @Mock private ProductRepository productRepository;
    @Mock private ProductDTOMapper productDTOMapper;

    @InjectMocks
    private HistoryServiceImpl historyService;

    private User user(Long id, String email) {
        User u = new User();
        u.setUserId(id);
        u.setEmail(email);
        return u;
    }

    @Test
    void recordSearch_savesTrimmedQuery() {
        User user = user(1L, "user1@example.com");
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(searchHistoryRepository.findByUserUserIdOrderBySearchedAtDesc(1L)).thenReturn(List.of());
        when(searchHistoryRepository.save(any(SearchHistory.class))).thenAnswer(inv -> inv.getArgument(0));

        SearchHistoryDTO dto = historyService.recordSearch(user.getEmail(), "  Batik Tulis  ");

        assertThat(dto.query()).isEqualTo("Batik Tulis");
        verify(searchHistoryRepository).save(any(SearchHistory.class));
    }

    @Test
    void recordSearch_blankQuery_returnsNull() {
        assertThat(historyService.recordSearch("user1@example.com", "   ")).isNull();
        verifyNoInteractions(userRepository);
    }

    @Test
    void recordSearch_userNotFound_throws() {
        when(userRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> historyService.recordSearch("nobody@example.com", "batik"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getSearchHistory_returnsMostRecentFirst() {
        User user = user(1L, "user1@example.com");
        SearchHistory h1 = new SearchHistory(user, "batik");
        h1.setSearchedAt(LocalDateTime.now());
        SearchHistory h2 = new SearchHistory(user, "syal");
        h2.setSearchedAt(LocalDateTime.now().minusMinutes(5));

        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(searchHistoryRepository.findByUserUserIdOrderBySearchedAtDesc(1L))
                .thenReturn(List.of(h1, h2));

        List<SearchHistoryDTO> result = historyService.getSearchHistory(user.getEmail());

        assertThat(result).hasSize(2);
        assertThat(result.get(0).query()).isEqualTo("batik");
        assertThat(result.get(1).query()).isEqualTo("syal");
    }

    @Test
    void recordProductView_savesView_andReturnsDto() {
        User user = user(1L, "user1@example.com");
        Product product = new Product();
        product.setProductId(10L);
        ProductDTO dto = new ProductDTO();
        dto.setProductId(10L);

        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        when(productViewRepository.findByUserUserIdAndProductProductId(1L, 10L)).thenReturn(Optional.empty());
        when(productViewRepository.findByUserUserIdOrderByViewedAtDesc(1L)).thenReturn(List.of());
        when(productDTOMapper.toDTO(product)).thenReturn(dto);

        ProductDTO result = historyService.recordProductView(user.getEmail(), 10L);

        assertThat(result.getProductId()).isEqualTo(10L);
        verify(productViewRepository).save(any(ProductView.class));
    }

    @Test
    void recordProductView_productNotFound_throws() {
        User user = user(1L, "user1@example.com");
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> historyService.recordProductView(user.getEmail(), 99L))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(productViewRepository, never()).save(any());
    }

    @Test
    void getViewedProducts_returnsProductsInOrder() {
        User user = user(1L, "user1@example.com");
        Product p1 = new Product();
        p1.setProductId(10L);
        Product p2 = new Product();
        p2.setProductId(20L);
        ProductView v1 = new ProductView(user, p1);
        v1.setViewedAt(LocalDateTime.now());
        ProductView v2 = new ProductView(user, p2);
        v2.setViewedAt(LocalDateTime.now().minusMinutes(10));

        ProductDTO dto1 = new ProductDTO();
        dto1.setProductId(10L);
        ProductDTO dto2 = new ProductDTO();
        dto2.setProductId(20L);

        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(productViewRepository.findTop30ByUserUserIdOrderByViewedAtDesc(1L)).thenReturn(List.of(v1, v2));
        when(productDTOMapper.toDTO(p1)).thenReturn(dto1);
        when(productDTOMapper.toDTO(p2)).thenReturn(dto2);

        List<ProductDTO> result = historyService.getViewedProducts(user.getEmail());

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getProductId()).isEqualTo(10L);
        assertThat(result.get(1).getProductId()).isEqualTo(20L);
    }

    @Test
    void clearHistory_deletesAll() {
        User user = user(1L, "user1@example.com");
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(searchHistoryRepository.findByUserUserIdOrderBySearchedAtDesc(1L)).thenReturn(List.of());

        historyService.clearHistory(user.getEmail());

        verify(productViewRepository).deleteByUserUserId(1L);
        verify(searchHistoryRepository).deleteAll(any());
    }

    @Test
    void getRecommendations_returnsTopSimilarProducts() {
        AccessibilityAttribute attr = new AccessibilityAttribute();
        attr.setName("Large Print");
        Product base = new Product();
        base.setProductId(1L);
        base.setAccessibilityAttributes(new java.util.HashSet<>(List.of(attr)));
        when(productRepository.findById(1L)).thenReturn(Optional.of(base));

        Product p1 = new Product();
        p1.setProductId(2L);
        ProductDTO dto = new ProductDTO();
        dto.setProductId(2L);
        when(productRepository.findSimilarByAccessibility(any(), eq(1L))).thenReturn(List.of(p1));
        when(productDTOMapper.toDTO(p1)).thenReturn(dto);

        List<ProductDTO> result = historyService.getRecommendations(1L, 6);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getProductId()).isEqualTo(2L);
    }
}
