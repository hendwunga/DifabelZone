package difabelzone.backend.service;

import difabelzone.backend.dto.response.CartDTO;
import difabelzone.backend.dto.response.ProductDTO;
import difabelzone.backend.entity.*;
import difabelzone.backend.exception.APIException;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.repository.CartItemRepository;
import difabelzone.backend.repository.CartRepository;
import difabelzone.backend.repository.ProductRepository;
import difabelzone.backend.service.impl.CartServiceImpl;
import difabelzone.backend.service.impl.FlashSalePriceResolver;
import difabelzone.backend.util.AuthUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock
    private CartRepository cartRepository;
    @Mock
    private AuthUtil authUtil;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private CartItemRepository cartItemRepository;
    @Mock
    private ModelMapper modelMapper;
    @Mock
    private FlashSalePriceResolver flashSalePriceResolver;

    @InjectMocks
    private CartServiceImpl cartService;

    private User user;
    private Product product;
    private Cart cart;
    private CartItem cartItem;
    private CartDTO cartDTO;
    private ProductDTO productDTO;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setUserId(1L);
        user.setEmail("test@example.com");

        product = new Product();
        product.setProductId(1L);
        product.setProductName("Test Product");
        product.setQuantity(10);
        product.setPrice(BigDecimal.valueOf(100));
        product.setDiscount(BigDecimal.valueOf(10));
        product.setSpecialPrice(BigDecimal.valueOf(90));

        cartItem = new CartItem();
        cartItem.setCartItemId(1L);
        cartItem.setProduct(product);
        cartItem.setCart(cart);
        cartItem.setQuantity(2);
        cartItem.setDiscount(BigDecimal.valueOf(10));
        cartItem.setProductPrice(BigDecimal.valueOf(90));

        cart = new Cart();
        cart.setCartId(1L);
        cart.setUser(user);
        cart.setTotalPrice(BigDecimal.valueOf(180));
        cart.setCartItems(new ArrayList<>(List.of(cartItem)));

        productDTO = new ProductDTO();
        productDTO.setProductId(1L);
        productDTO.setProductName("Test Product");
        productDTO.setQuantity(2);
        productDTO.setSpecialPrice(BigDecimal.valueOf(90));

        lenient().when(flashSalePriceResolver.effectivePrice(any(Product.class)))
                .thenReturn(BigDecimal.valueOf(90));

        cartDTO = new CartDTO();
        cartDTO.setCartId(1L);
        cartDTO.setTotalPrice(BigDecimal.valueOf(180));
        cartDTO.setProducts(List.of(productDTO));
    }

    @Test
    void addProductToCart_success() {
        Cart emptyCart = new Cart();
        emptyCart.setCartId(1L);
        emptyCart.setUser(user);
        emptyCart.setTotalPrice(BigDecimal.ZERO);
        emptyCart.setCartItems(new ArrayList<>());

        when(authUtil.loggedInEmail()).thenReturn("test@example.com");
        when(cartRepository.findCartByEmail("test@example.com")).thenReturn(emptyCart);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(cartItemRepository.findCartItemByProductIdAndCartId(1L, 1L)).thenReturn(null);
        when(cartItemRepository.save(any(CartItem.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(cartRepository.save(any(Cart.class))).thenReturn(emptyCart);
        when(modelMapper.map(emptyCart, CartDTO.class)).thenReturn(cartDTO);
        CartDTO result = cartService.addProductToCart(1L, 2);

        assertThat(result).isNotNull();
        assertThat(result.getCartId()).isEqualTo(1L);
        assertThat(result.getTotalPrice()).isEqualByComparingTo(BigDecimal.valueOf(180));
        verify(cartItemRepository, times(1)).save(any(CartItem.class));
        verify(cartRepository, times(1)).save(any(Cart.class));
    }

    @Test
    void addProductToCart_productAlreadyInCart_throwsException() {
        Cart existingCart = new Cart();
        existingCart.setCartId(1L);
        existingCart.setUser(user);
        existingCart.setTotalPrice(BigDecimal.ZERO);
        existingCart.setCartItems(new ArrayList<>());

        when(authUtil.loggedInEmail()).thenReturn("test@example.com");
        when(cartRepository.findCartByEmail("test@example.com")).thenReturn(existingCart);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(cartItemRepository.findCartItemByProductIdAndCartId(1L, 1L)).thenReturn(cartItem);

        assertThatThrownBy(() -> cartService.addProductToCart(1L, 2))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void addProductToCart_productOutOfStock_throwsException() {
        product.setQuantity(0);

        Cart existingCart = new Cart();
        existingCart.setCartId(1L);
        existingCart.setUser(user);
        existingCart.setTotalPrice(BigDecimal.ZERO);
        existingCart.setCartItems(new ArrayList<>());

        when(authUtil.loggedInEmail()).thenReturn("test@example.com");
        when(cartRepository.findCartByEmail("test@example.com")).thenReturn(existingCart);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(cartItemRepository.findCartItemByProductIdAndCartId(1L, 1L)).thenReturn(null);

        assertThatThrownBy(() -> cartService.addProductToCart(1L, 2))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("not available");
    }

    @Test
    void addProductToCart_insufficientStock_throwsException() {
        product.setQuantity(1);

        Cart existingCart = new Cart();
        existingCart.setCartId(1L);
        existingCart.setUser(user);
        existingCart.setTotalPrice(BigDecimal.ZERO);
        existingCart.setCartItems(new ArrayList<>());

        when(authUtil.loggedInEmail()).thenReturn("test@example.com");
        when(cartRepository.findCartByEmail("test@example.com")).thenReturn(existingCart);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(cartItemRepository.findCartItemByProductIdAndCartId(1L, 1L)).thenReturn(null);

        assertThatThrownBy(() -> cartService.addProductToCart(1L, 2))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("less than or equal");
    }

    @Test
    void getCart_success() {
        when(cartRepository.findCartByEmailAndCartId("test@example.com", 1L)).thenReturn(cart);
        when(modelMapper.map(cart, CartDTO.class)).thenReturn(cartDTO);
        when(modelMapper.map(product, ProductDTO.class)).thenReturn(productDTO);

        CartDTO result = cartService.getCart("test@example.com", 1L);

        assertThat(result).isNotNull();
        assertThat(result.getCartId()).isEqualTo(1L);
        assertThat(result.getProducts()).hasSize(1);
    }

    @Test
    void getCart_notFound_throwsException() {
        when(cartRepository.findCartByEmailAndCartId("test@example.com", 99L)).thenReturn(null);

        assertThatThrownBy(() -> cartService.getCart("test@example.com", 99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Cart");
    }

    @Test
    void updateProductQuantityInCart_increment_success() {
        when(authUtil.loggedInEmail()).thenReturn("test@example.com");
        when(cartRepository.findCartByEmail("test@example.com")).thenReturn(cart);
        when(cartRepository.findById(1L)).thenReturn(Optional.of(cart));
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(cartItemRepository.findCartItemByProductIdAndCartId(1L, 1L)).thenReturn(cartItem);
        when(cartItemRepository.save(any(CartItem.class))).thenReturn(cartItem);
        when(cartRepository.save(any(Cart.class))).thenReturn(cart);
        when(modelMapper.map(cart, CartDTO.class)).thenReturn(cartDTO);
        when(modelMapper.map(product, ProductDTO.class)).thenReturn(productDTO);

        CartDTO result = cartService.updateProductQuantityInCart(1L, 1);

        assertThat(result).isNotNull();
        verify(cartItemRepository, times(1)).save(any(CartItem.class));
    }

    @Test
    void updateProductQuantityInCart_decrement_success() {
        when(authUtil.loggedInEmail()).thenReturn("test@example.com");
        when(cartRepository.findCartByEmail("test@example.com")).thenReturn(cart);
        when(cartRepository.findById(1L)).thenReturn(Optional.of(cart));
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(cartItemRepository.findCartItemByProductIdAndCartId(1L, 1L)).thenReturn(cartItem);
        when(cartItemRepository.save(any(CartItem.class))).thenReturn(cartItem);
        when(cartRepository.save(any(Cart.class))).thenReturn(cart);
        when(modelMapper.map(cart, CartDTO.class)).thenReturn(cartDTO);
        when(modelMapper.map(product, ProductDTO.class)).thenReturn(productDTO);

        CartDTO result = cartService.updateProductQuantityInCart(1L, -1);

        assertThat(result).isNotNull();
        verify(cartItemRepository, times(1)).save(any(CartItem.class));
    }

    @Test
    void deleteProductFromCart_success() {
        when(cartRepository.findById(1L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findCartItemByProductIdAndCartId(1L, 1L)).thenReturn(cartItem);
        doNothing().when(cartItemRepository).deleteCartItemByProductIdAndCartId(1L, 1L);

        String result = cartService.deleteProductFromCart(1L, 1L);

        assertThat(result).contains("removed from the cart");
        verify(cartItemRepository, times(1)).deleteCartItemByProductIdAndCartId(1L, 1L);
    }

    @Test
    void getAllCarts_empty_throwsException() {
        when(cartRepository.findAll()).thenReturn(List.of());

        assertThatThrownBy(() -> cartService.getAllCarts())
                .isInstanceOf(APIException.class)
                .hasMessageContaining("No cart exists");
    }
}
