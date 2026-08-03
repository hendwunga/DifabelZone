package difabelzone.backend.service;

import difabelzone.backend.dto.response.CartDTO;
import difabelzone.backend.dto.response.ProductDTO;
import difabelzone.backend.dto.response.ProductResponse;
import difabelzone.backend.entity.Cart;
import difabelzone.backend.entity.CartItem;
import difabelzone.backend.entity.Category;
import difabelzone.backend.entity.Product;
import difabelzone.backend.exception.APIException;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.repository.CartRepository;
import difabelzone.backend.repository.CategoryRepository;
import difabelzone.backend.repository.ProductRepository;
import difabelzone.backend.service.impl.FlashSalePriceResolver;
import difabelzone.backend.service.impl.ProductServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private CartRepository cartRepository;
    @Mock
    private CartService cartService;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private FileService fileService;
    @Mock
    private ProductImageService productImageService;
    @Mock
    private ReviewService reviewService;
    @Mock
    private ModelMapper modelMapper;
    @Mock
    private FlashSalePriceResolver flashSalePriceResolver;

    @InjectMocks
    private ProductServiceImpl productService;

    private Category category;
    private Product product;
    private ProductDTO productDTO;
    private Cart cart;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(productService, "path", "test-path");
        ReflectionTestUtils.setField(productService, "imageBaseUrl", "http://test.com/images");
        lenient().when(flashSalePriceResolver.activeFlashPrice(any(Long.class))).thenReturn(Optional.empty());
        lenient().when(flashSalePriceResolver.activeFlashPricesFor(anyCollection())).thenReturn(java.util.Map.of());

        category = new Category();
        category.setCategoryId(1L);
        category.setCategoryName("Test Category");
        category.setProducts(new ArrayList<>());

        product = new Product();
        product.setProductId(1L);
        product.setProductName("Test Product");
        product.setDescription("Test Description");
        product.setQuantity(10);
        product.setPrice(BigDecimal.valueOf(100));
        product.setDiscount(BigDecimal.valueOf(10));
        product.setSpecialPrice(BigDecimal.valueOf(90));
        product.setImage("default.png");
        product.setCategory(category);

        productDTO = new ProductDTO();
        productDTO.setProductId(1L);
        productDTO.setProductName("Test Product");
        productDTO.setDescription("Test Description");
        productDTO.setQuantity(10);
        productDTO.setPrice(BigDecimal.valueOf(100));
        productDTO.setDiscount(BigDecimal.valueOf(10));
        productDTO.setSpecialPrice(BigDecimal.valueOf(90));
        productDTO.setImage("http://test.com/images/default.png");

        CartItem cartItem = new CartItem();
        cartItem.setCartItemId(1L);
        cartItem.setProduct(product);
        cartItem.setQuantity(2);

        cart = new Cart();
        cart.setCartId(1L);
        cart.setCartItems(new ArrayList<>(List.of(cartItem)));
    }

    @Test
    void addProduct_success() {
        Category cat = new Category();
        cat.setCategoryId(1L);
        cat.setCategoryName("Test Category");
        cat.setProducts(new ArrayList<>());

        Product inputProduct = new Product();
        inputProduct.setProductName("Test Product");
        inputProduct.setPrice(BigDecimal.valueOf(100));
        inputProduct.setDiscount(BigDecimal.valueOf(10));

        Product savedProduct = new Product();
        savedProduct.setProductId(1L);
        savedProduct.setProductName("Test Product");
        savedProduct.setDescription("Test Description");
        savedProduct.setQuantity(10);
        savedProduct.setPrice(BigDecimal.valueOf(100));
        savedProduct.setDiscount(BigDecimal.valueOf(10));
        savedProduct.setSpecialPrice(BigDecimal.valueOf(90));
        savedProduct.setImage("default.png");
        savedProduct.setCategory(cat);

        ProductDTO expectedDTO = new ProductDTO();
        expectedDTO.setProductId(1L);
        expectedDTO.setProductName("Test Product");
        expectedDTO.setPrice(BigDecimal.valueOf(100));
        expectedDTO.setDiscount(BigDecimal.valueOf(10));
        expectedDTO.setSpecialPrice(BigDecimal.valueOf(90));
        expectedDTO.setImage("default.png");

        when(categoryRepository.findById(1L)).thenReturn(Optional.of(cat));
        when(modelMapper.map(productDTO, Product.class)).thenReturn(inputProduct);
        when(productRepository.save(any(Product.class))).thenReturn(savedProduct);
        when(modelMapper.map(savedProduct, ProductDTO.class)).thenReturn(expectedDTO);

        ProductDTO result = productService.addProduct(1L, productDTO);

        assertThat(result).isNotNull();
        assertThat(result.getProductName()).isEqualTo("Test Product");
        verify(productRepository, times(1)).save(any(Product.class));
    }

    @Test
    void addProduct_categoryNotFound_throwsException() {
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.addProduct(99L, productDTO))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Category");
    }

    @Test
    void getProductById_success() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(modelMapper.map(product, ProductDTO.class)).thenReturn(productDTO);

        ProductDTO result = productService.getProductById(1L);

        assertThat(result).isNotNull();
        assertThat(result.getProductId()).isEqualTo(1L);
    }

    @Test
    void getProductById_notFound_throwsException() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProductById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Product");
    }

    @Test
    void getAllProducts_success() {
        Page<Product> productPage = mock(Page.class);
        when(productPage.getContent()).thenReturn(List.of(product));
        when(productPage.getNumber()).thenReturn(0);
        when(productPage.getSize()).thenReturn(10);
        when(productPage.getTotalElements()).thenReturn(1L);
        when(productPage.getTotalPages()).thenReturn(1);
        when(productPage.isLast()).thenReturn(true);

        ProductDTO mappedDTO = new ProductDTO();
        mappedDTO.setProductId(1L);
        mappedDTO.setProductName("Test Product");
        mappedDTO.setImage("default.png");

        when(productRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(productPage);
        when(modelMapper.map(product, ProductDTO.class)).thenReturn(mappedDTO);
        when(reviewService.getAverageAccessibilityScore(anyLong())).thenReturn(0.0);

        ProductResponse response = productService.getAllProducts(0, 10, "productId", "asc",
                "Test", null, null, null, null, null, null, null, "any", null);

        assertThat(response).isNotNull();
        assertThat(response.getContent()).hasSize(1);
        assertThat(response.getContent().get(0).getImage()).isEqualTo("http://test.com/images/default.png");
        verify(productRepository, times(1)).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void getAllProducts_invalidSortBy_throwsException() {
        assertThatThrownBy(() -> productService.getAllProducts(0, 10, "unknownField", "asc",
                null, null, null, null, null, null, null, null, "any", null))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("Invalid sortBy");
        verify(productRepository, never()).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void getAllProducts_sellerIdFilter_passesToRepository() {
        Page<Product> productPage = mock(Page.class);
        when(productPage.getContent()).thenReturn(List.of(product));
        when(productPage.getNumber()).thenReturn(0);
        when(productPage.getSize()).thenReturn(10);
        when(productPage.getTotalElements()).thenReturn(1L);
        when(productPage.getTotalPages()).thenReturn(1);
        when(productPage.isLast()).thenReturn(true);
        when(productRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(productPage);
        when(modelMapper.map(product, ProductDTO.class)).thenReturn(productDTO);
        when(reviewService.getAverageAccessibilityScore(anyLong())).thenReturn(0.0);

        ProductResponse response = productService.getAllProducts(0, 10, "productId", "asc",
                null, null, null, 2L, null, null, null, null, "any", null);

        assertThat(response).isNotNull();
        assertThat(response.getContent()).hasSize(1);
        verify(productRepository, times(1)).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void getAllProducts_priceAliasSort_works() {
        Page<Product> productPage = mock(Page.class);
        when(productPage.getContent()).thenReturn(List.of(product));
        when(productPage.getNumber()).thenReturn(0);
        when(productPage.getSize()).thenReturn(10);
        when(productPage.getTotalElements()).thenReturn(1L);
        when(productPage.getTotalPages()).thenReturn(1);
        when(productPage.isLast()).thenReturn(true);
        when(productRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(productPage);
        when(modelMapper.map(product, ProductDTO.class)).thenReturn(productDTO);
        when(reviewService.getAverageAccessibilityScore(anyLong())).thenReturn(0.0);

        ProductResponse response = productService.getAllProducts(0, 10, "price", "asc",
                null, null, null, null, null, null, null, null, "any", null);

        assertThat(response).isNotNull();
        verify(productRepository, times(1)).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void getAllProducts_sortByAccessibilityScore_sortsAcrossEntireDataset() {
        Product product2 = new Product();
        product2.setProductId(2L);
        product2.setProductName("Product 2");
        product2.setSpecialPrice(BigDecimal.valueOf(80));
        Product product3 = new Product();
        product3.setProductId(3L);
        product3.setProductName("Product 3");
        product3.setSpecialPrice(BigDecimal.valueOf(70));

        when(productRepository.findAll(any(Specification.class), any(Sort.class)))
                .thenReturn(List.of(product, product2, product3));
        when(modelMapper.map(any(Product.class), eq(ProductDTO.class))).thenAnswer(invocation -> {
            Product p = invocation.getArgument(0);
            ProductDTO dto = new ProductDTO();
            dto.setProductId(p.getProductId());
            dto.setProductName(p.getProductName());
            dto.setSpecialPrice(p.getSpecialPrice());
            return dto;
        });
        when(reviewService.getAverageAccessibilityScores(anyList())).thenReturn(Map.of(1L, 2.0, 2L, 5.0, 3L, 3.5));
        when(reviewService.getAverageRatings(anyList())).thenReturn(Map.of());

        ProductResponse response = productService.getAllProducts(0, 10, "accessibilityScore", "desc",
                null, null, null, null, null, null, null, null, "any", null);

        assertThat(response.getContent()).extracting(ProductDTO::getProductId).containsExactly(2L, 3L, 1L);
        assertThat(response.getTotalElements()).isEqualTo(3);
        assertThat(response.getTotalPages()).isEqualTo(1);
        verify(productRepository, times(1)).findAll(any(Specification.class), any(Sort.class));
    }

    @Test
    void getAllProducts_minAccessibilityScore_filtersAndPaginatesCorrectly() {
        Product product2 = new Product();
        product2.setProductId(2L);
        product2.setProductName("Product 2");
        product2.setSpecialPrice(BigDecimal.valueOf(80));
        Product product3 = new Product();
        product3.setProductId(3L);
        product3.setProductName("Product 3");
        product3.setSpecialPrice(BigDecimal.valueOf(70));

        when(productRepository.findAll(any(Specification.class), any(Sort.class)))
                .thenReturn(List.of(product, product2, product3));
        when(modelMapper.map(any(Product.class), eq(ProductDTO.class))).thenAnswer(invocation -> {
            Product p = invocation.getArgument(0);
            ProductDTO dto = new ProductDTO();
            dto.setProductId(p.getProductId());
            dto.setProductName(p.getProductName());
            dto.setSpecialPrice(p.getSpecialPrice());
            return dto;
        });
        when(reviewService.getAverageAccessibilityScores(anyList())).thenReturn(Map.of(1L, 4.5, 2L, 2.0, 3L, 3.0));
        when(reviewService.getAverageRatings(anyList())).thenReturn(Map.of());

        ProductResponse response = productService.getAllProducts(0, 1, "productId", "asc",
                null, null, null, null, null, null, null, null, "any", 3.0);

        assertThat(response.getContent()).extracting(ProductDTO::getProductId).containsExactly(1L);
        assertThat(response.getTotalElements()).isEqualTo(2);
        assertThat(response.getTotalPages()).isEqualTo(2);
        assertThat(response.isLastPage()).isFalse();
    }

    @Test
    void getAllProducts_accessibilitySort_withNoReviews_handlesZeroScores() {
        when(productRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(product));
        when(modelMapper.map(any(Product.class), eq(ProductDTO.class))).thenAnswer(invocation -> {
            Product p = invocation.getArgument(0);
            ProductDTO dto = new ProductDTO();
            dto.setProductId(p.getProductId());
            dto.setProductName(p.getProductName());
            dto.setSpecialPrice(p.getSpecialPrice());
            return dto;
        });
        when(reviewService.getAverageAccessibilityScores(anyList())).thenReturn(Map.of());
        when(reviewService.getAverageRatings(anyList())).thenReturn(Map.of());

        ProductResponse response = productService.getAllProducts(0, 10, "accessibilityScore", "asc",
                null, null, null, null, null, null, null, null, "any", null);

        assertThat(response.getContent()).hasSize(1);
        assertThat(response.getContent().get(0).getAverageAccessibilityScore()).isEqualTo(0.0);
    }

    @Test
    void updateProduct_success() {
        ProductDTO updateDTO = new ProductDTO();
        updateDTO.setProductName("Updated Product");
        updateDTO.setDescription("Updated Description");
        updateDTO.setQuantity(20);
        updateDTO.setDiscount(BigDecimal.valueOf(15));
        updateDTO.setPrice(BigDecimal.valueOf(200));

        Product mappedProduct = new Product();
        mappedProduct.setProductName("Updated Product");
        mappedProduct.setDescription("Updated Description");
        mappedProduct.setQuantity(20);
        mappedProduct.setDiscount(BigDecimal.valueOf(15));
        mappedProduct.setPrice(BigDecimal.valueOf(200));

        ProductDTO updatedDTO = new ProductDTO();
        updatedDTO.setProductId(1L);
        updatedDTO.setProductName("Updated Product");
        updatedDTO.setDescription("Updated Description");
        updatedDTO.setQuantity(20);
        updatedDTO.setDiscount(BigDecimal.valueOf(15));
        updatedDTO.setPrice(BigDecimal.valueOf(200));
        updatedDTO.setSpecialPrice(BigDecimal.valueOf(185));

        CartDTO cartDTO = new CartDTO();
        cartDTO.setCartId(1L);

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(modelMapper.map(updateDTO, Product.class)).thenReturn(mappedProduct);
        when(productRepository.save(any(Product.class))).thenReturn(product);
        when(cartRepository.findCartsByProductId(1L)).thenReturn(List.of(cart));
        when(modelMapper.map(any(Cart.class), eq(CartDTO.class))).thenReturn(cartDTO);
        when(modelMapper.map(any(Product.class), eq(ProductDTO.class))).thenReturn(updatedDTO);
        doNothing().when(cartService).updateProductInCarts(1L, 1L);

        ProductDTO result = productService.updateProduct(updateDTO, 1L);

        assertThat(result).isNotNull();
        assertThat(result.getProductName()).isEqualTo("Updated Product");
        verify(productRepository, times(1)).save(any(Product.class));
        verify(cartService, times(1)).updateProductInCarts(1L, 1L);
    }

    @Test
    void updateProduct_notFound_throwsException() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.updateProduct(productDTO, 99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Product");
    }

    @Test
    void deleteProduct_success() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(cartRepository.findCartsByProductId(1L)).thenReturn(List.of(cart));
        when(cartService.deleteProductFromCart(1L, 1L)).thenReturn("removed");
        doNothing().when(productRepository).delete(product);
        when(modelMapper.map(product, ProductDTO.class)).thenReturn(productDTO);

        ProductDTO result = productService.deleteProduct(1L);

        assertThat(result).isNotNull();
        assertThat(result.getProductName()).isEqualTo("Test Product");
        verify(productRepository, times(1)).delete(product);
        verify(cartService, times(1)).deleteProductFromCart(1L, 1L);
    }

    @Test
    void deleteProduct_notFound_throwsException() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.deleteProduct(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Product");
    }
}
