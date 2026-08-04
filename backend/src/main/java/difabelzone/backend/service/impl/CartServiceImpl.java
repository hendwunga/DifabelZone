package difabelzone.backend.service.impl;

import difabelzone.backend.exception.APIException;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.entity.Cart;
import difabelzone.backend.entity.CartItem;
import difabelzone.backend.entity.Product;
import difabelzone.backend.dto.response.CartDTO;
import difabelzone.backend.dto.response.ProductDTO;
import difabelzone.backend.repository.CartItemRepository;
import difabelzone.backend.repository.CartRepository;
import difabelzone.backend.repository.ProductRepository;
import difabelzone.backend.util.AuthUtil;
import jakarta.transaction.Transactional;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import difabelzone.backend.service.CartService;

@Service
public class CartServiceImpl implements CartService {

     private final CartRepository cartRepository;
     private final AuthUtil authUtil;
     private final ProductRepository productRepository;
     private final CartItemRepository cartItemRepository;
     private final ModelMapper modelMapper;
     private final FlashSalePriceResolver flashSalePriceResolver;

     public CartServiceImpl(CartRepository cartRepository, AuthUtil authUtil, ProductRepository productRepository, CartItemRepository cartItemRepository, ModelMapper modelMapper, FlashSalePriceResolver flashSalePriceResolver) {
          this.cartRepository = cartRepository;
          this.authUtil = authUtil;
          this.productRepository = productRepository;
          this.cartItemRepository = cartItemRepository;
          this.modelMapper = modelMapper;
          this.flashSalePriceResolver = flashSalePriceResolver;
     }


     @Override
     public CartDTO addProductToCart(Long productId, Integer quantity) {
          Cart cart  = createCart();

          Product product = productRepository.findById(productId)
                  .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));

          CartItem cartItem = cartItemRepository.findCartItemByProductIdAndCartId(cart.getCartId(), productId);

          if (cartItem != null) {
               throw new APIException("Product " + product.getProductName() + " already exists in the cart");
          }

          if (product.getQuantity() == null || product.getQuantity() == 0) {
               throw new APIException(product.getProductName() + " is not available");
          }

          if (product.getQuantity() < quantity) {
               throw new APIException("Please, make an order of the " + product.getProductName()
                       + " less than or equal to the quantity " + product.getQuantity() + ".");
          }

          CartItem newCartItem = new CartItem();

          newCartItem.setProduct(product);
          newCartItem.setCart(cart);
          newCartItem.setQuantity(quantity);
          newCartItem.setDiscount(product.getDiscount());
          newCartItem.setProductPrice(flashSalePriceResolver.effectivePrice(product));

          cartItemRepository.save(newCartItem);

          cart.setTotalPrice(cart.getTotalPrice().add(newCartItem.getProductPrice().multiply(BigDecimal.valueOf(quantity))));

          cartRepository.save(cart);

          CartDTO cartDTO = modelMapper.map(cart, CartDTO.class);

          List<CartItem> cartItems = cart.getCartItems();

          Stream<ProductDTO> productStream = cartItems.stream().map(item -> {
               ProductDTO map = modelMapper.map(item.getProduct(), ProductDTO.class);
               map.setQuantity(item.getQuantity());
               return map;
          });

          cartDTO.setProducts(productStream.toList());

          return cartDTO;
     }

     @Override
     public List<CartDTO> getAllCarts() {
          List<Cart> carts = cartRepository.findAll();

          if (carts.size() == 0) {
               throw new APIException("No cart exists");
          }

          List<CartDTO> cartDTOs = carts.stream().map(cart -> {
               CartDTO cartDTO = modelMapper.map(cart, CartDTO.class);

               List<ProductDTO> products = cart.getCartItems().stream().map(cartItem -> {
                    ProductDTO productDTO = modelMapper.map(cartItem.getProduct(), ProductDTO.class);
                    productDTO.setQuantity(cartItem.getQuantity());
                    return productDTO;
               }).collect(Collectors.toList());


               cartDTO.setProducts(products);

               return cartDTO;

          }).collect(Collectors.toList());

          return cartDTOs;
     }

     @Override
     public CartDTO getCart(String emailId, Long cartId) {
          Cart cart = cartRepository.findCartByEmailAndCartId(emailId, cartId);
          if (cart == null){
               throw new ResourceNotFoundException("Cart", "cartId", cartId);
          }
          CartDTO cartDTO = modelMapper.map(cart, CartDTO.class);
          cart.getCartItems().forEach(c ->
                  c.getProduct().setQuantity(c.getQuantity()));
          List<ProductDTO> products = cart.getCartItems().stream()
                  .map(p -> modelMapper.map(p.getProduct(), ProductDTO.class))
                  .toList();
          cartDTO.setProducts(products);
          return cartDTO;
     }

     @Transactional
     @Override
     public CartDTO updateProductQuantityInCart(Long productId, Integer quantity) {

          String emailId = authUtil.loggedInEmail();
          Cart userCart = cartRepository.findCartByEmail(emailId);
          Long cartId  = userCart.getCartId();

          Cart cart = cartRepository.findById(cartId)
                  .orElseThrow(() -> new ResourceNotFoundException("Cart", "cartId", cartId));

          Product product = productRepository.findById(productId)
                  .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));

          if (product.getQuantity() == null || product.getQuantity() == 0) {
               throw new APIException(product.getProductName() + " is not available");
          }

          if (product.getQuantity() < quantity) {
               throw new APIException("Please, make an order of the " + product.getProductName()
                       + " less than or equal to the quantity " + product.getQuantity() + ".");
          }

          CartItem cartItem = cartItemRepository.findCartItemByProductIdAndCartId(cartId, productId);

          if (cartItem == null) {
               throw new APIException("Product " + product.getProductName() + " not available in the cart!!!");
          }

          int newQuantity = cartItem.getQuantity() + quantity;

          if (newQuantity < 0) {
               throw new APIException("The resulting quantity cannot be negative.");
          }

          if (newQuantity == 0){
               deleteProductFromCart(cartId, productId);
          } else {
               cartItem.setProductPrice(flashSalePriceResolver.effectivePrice(product));
               cartItem.setQuantity(cartItem.getQuantity() + quantity);
               cartItem.setDiscount(product.getDiscount());
               cart.setTotalPrice(cart.getTotalPrice().add(cartItem.getProductPrice().multiply(BigDecimal.valueOf(quantity))));
               cartRepository.save(cart);
          }

          CartItem updatedItem = cartItemRepository.save(cartItem);
          if(updatedItem.getQuantity() == 0){
               cartItemRepository.deleteById(updatedItem.getCartItemId());
          }


          CartDTO cartDTO = modelMapper.map(cart, CartDTO.class);

          List<CartItem> cartItems = cart.getCartItems();

          Stream<ProductDTO> productStream = cartItems.stream().map(item -> {
               ProductDTO prd = modelMapper.map(item.getProduct(), ProductDTO.class);
               prd.setQuantity(item.getQuantity());
               return prd;
          });


          cartDTO.setProducts(productStream.toList());

          return cartDTO;
     }


     private Cart createCart() {
          Cart userCart  = cartRepository.findCartByEmail(authUtil.loggedInEmail());
          if(userCart != null){
               return userCart;
          }

          Cart cart = new Cart();
          cart.setTotalPrice(BigDecimal.ZERO);
          cart.setUser(authUtil.loggedInUser());
          Cart newCart =  cartRepository.save(cart);

          return newCart;
     }


     @Transactional
     @Override
     public String deleteProductFromCart(Long cartId, Long productId) {
          Cart cart = cartRepository.findById(cartId)
                  .orElseThrow(() -> new ResourceNotFoundException("Cart", "cartId", cartId));

          CartItem cartItem = cartItemRepository.findCartItemByProductIdAndCartId(cartId, productId);

          if (cartItem == null) {
               throw new ResourceNotFoundException("Product", "productId", productId);
          }

          cart.setTotalPrice(cart.getTotalPrice()
                  .subtract(cartItem.getProductPrice().multiply(BigDecimal.valueOf(cartItem.getQuantity()))));

          cartItemRepository.deleteCartItemByProductIdAndCartId(cartId, productId);

          return "Product " + cartItem.getProduct().getProductName() + " removed from the cart !!!";
     }


     @Override
     public void updateProductInCarts(Long cartId, Long productId) {
          Cart cart = cartRepository.findById(cartId)
                  .orElseThrow(() -> new ResourceNotFoundException("Cart", "cartId", cartId));

          Product product = productRepository.findById(productId)
                  .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));

          CartItem cartItem = cartItemRepository.findCartItemByProductIdAndCartId(cartId, productId);

          if (cartItem == null) {
               throw new APIException("Product " + product.getProductName() + " not available in the cart!!!");
          }

          BigDecimal cartPrice = cart.getTotalPrice()
                  .subtract(cartItem.getProductPrice().multiply(BigDecimal.valueOf(cartItem.getQuantity())));

          cartItem.setProductPrice(flashSalePriceResolver.effectivePrice(product));

          cart.setTotalPrice(cartPrice
                  .add(cartItem.getProductPrice().multiply(BigDecimal.valueOf(cartItem.getQuantity()))));

          cartItem = cartItemRepository.save(cartItem);
     }

}
