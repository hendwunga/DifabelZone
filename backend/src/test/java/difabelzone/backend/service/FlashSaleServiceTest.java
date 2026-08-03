package difabelzone.backend.service;

import difabelzone.backend.dto.response.FlashSaleDTO;
import difabelzone.backend.entity.FlashSale;
import difabelzone.backend.entity.Product;
import difabelzone.backend.exception.APIException;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.repository.FlashSaleRepository;
import difabelzone.backend.repository.ProductRepository;
import difabelzone.backend.service.impl.FlashSaleServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.cache.CacheManager;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FlashSaleServiceTest {

    @Mock private FlashSaleRepository flashSaleRepository;
    @Mock private ProductRepository productRepository;
    @Mock private ModelMapper modelMapper;
    @Mock private CacheManager cacheManager;

    @InjectMocks
    private FlashSaleServiceImpl flashSaleService;

    @Test
    void createFlashSale_success() {
        Long productId = 1L;
        Product product = new Product(); product.setProductId(productId); product.setProductName("Test");
        LocalDateTime future = LocalDateTime.now().plusDays(1);
        LocalDateTime later = LocalDateTime.now().plusDays(2);
        FlashSaleDTO dto = new FlashSaleDTO(null, "Sale", 20.0, future, later, true, productId, null);

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(flashSaleRepository.findByIsActiveTrueAndStartsAtBeforeAndEndsAtAfter(any(), any()))
                .thenReturn(List.of());
        when(flashSaleRepository.save(any(FlashSale.class))).thenAnswer(inv -> {
            FlashSale fs = inv.getArgument(0);
            fs.setFlashSaleId(1L);
            return fs;
        });

        FlashSaleDTO result = flashSaleService.createFlashSale(dto);

        assertThat(result.title()).isEqualTo("Sale");
        assertThat(result.discountPercent()).isEqualTo(20.0);
        verify(flashSaleRepository).save(any(FlashSale.class));
    }

    @Test
    void createFlashSale_startAfterEnd_throwsException() {
        LocalDateTime start = LocalDateTime.now().plusDays(2);
        LocalDateTime end = LocalDateTime.now().plusDays(1);
        FlashSaleDTO dto = new FlashSaleDTO(null, "Bad", 10.0, start, end, true, 1L, null);
        Product product = new Product(); product.setProductId(1L);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> flashSaleService.createFlashSale(dto))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("Start time must be before end time");
    }

    @Test
    void createFlashSale_pastStart_throwsException() {
        LocalDateTime past = LocalDateTime.now().minusDays(1);
        LocalDateTime future = LocalDateTime.now().plusDays(1);
        FlashSaleDTO dto = new FlashSaleDTO(null, "Past", 10.0, past, future, true, 1L, null);
        Product product = new Product(); product.setProductId(1L);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> flashSaleService.createFlashSale(dto))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("Start time must be in the future");
    }

    @Test
    void getActiveFlashSales_returnsList() {
        Product product = new Product(); product.setProductId(1L); product.setProductName("P1");
        FlashSale sale = new FlashSale(); sale.setFlashSaleId(1L); sale.setTitle("Sale");
        sale.setDiscountPercent(15.0); sale.setActive(true); sale.setProduct(product);
        sale.setStartsAt(LocalDateTime.now().minusHours(1));
        sale.setEndsAt(LocalDateTime.now().plusHours(1));

        when(flashSaleRepository.findByIsActiveTrueAndStartsAtBeforeAndEndsAtAfter(any(), any()))
                .thenReturn(List.of(sale));

        List<FlashSaleDTO> result = flashSaleService.getActiveFlashSales();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).title()).isEqualTo("Sale");
    }

    @Test
    void deleteFlashSale_success() {
        FlashSale sale = new FlashSale(); sale.setFlashSaleId(1L);
        when(flashSaleRepository.findById(1L)).thenReturn(Optional.of(sale));

        flashSaleService.deleteFlashSale(1L);

        verify(flashSaleRepository).delete(sale);
    }

    @Test
    void deleteFlashSale_notFound_throwsException() {
        when(flashSaleRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> flashSaleService.deleteFlashSale(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("FlashSale");
    }
}
