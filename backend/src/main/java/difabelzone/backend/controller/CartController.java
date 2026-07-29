package difabelzone.backend.controller;

import difabelzone.backend.entity.Cart;
import difabelzone.backend.dto.response.CartDTO;
import difabelzone.backend.repository.CartRepository;
import difabelzone.backend.service.CartService;
import difabelzone.backend.util.AuthUtil;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Tag(name = "Cart", description = "Shopping cart management")
public class CartController {

     private final CartRepository cartRepository;
     private final AuthUtil authUtil;
     private final CartService cartService;

     public CartController(CartRepository cartRepository, AuthUtil authUtil, CartService cartService) {
          this.cartRepository = cartRepository;
          this.authUtil = authUtil;
          this.cartService = cartService;
     }

     @Operation(summary = "Add product to cart", description = "Add a product with specified quantity to the authenticated user's cart")
     @PostMapping("/carts/products/{productId}/quantity/{quantity}")
     public ResponseEntity<CartDTO> addProductToCart(@PathVariable Long productId,
                                                     @PathVariable Integer quantity){
          CartDTO cartDTO = cartService.addProductToCart(productId, quantity);
          return new ResponseEntity<CartDTO>(cartDTO, HttpStatus.CREATED);
     }
     @Operation(summary = "Get all carts", description = "Get all carts in the system (Admin)")
     @GetMapping("/carts")
     public ResponseEntity<List<CartDTO>> getCarts() {
          List<CartDTO> cartDTOs = cartService.getAllCarts();
          return new ResponseEntity<List<CartDTO>>(cartDTOs, HttpStatus.FOUND);
     }

     @Operation(summary = "Get user cart", description = "Get the authenticated user's cart")
     @GetMapping("/users/cart")
     public ResponseEntity<CartDTO> getCartById(){
          String emailId = authUtil.loggedInEmail();
          Cart cart = cartRepository.findCartByEmail(emailId);
          if (cart == null) {
               return new ResponseEntity<>(new CartDTO(), HttpStatus.OK);
          }
          Long cartId = cart.getCartId();
          CartDTO cartDTO = cartService.getCart(emailId, cartId);
          return new ResponseEntity<CartDTO>(cartDTO, HttpStatus.OK);
     }

     @Operation(summary = "Update product quantity in cart", description = "Increment or decrement product quantity in cart")
     @PutMapping("/carts/products/{productId}/quantity/{operation}")
     public ResponseEntity<CartDTO> updateCartProduct(@PathVariable Long productId,
                                                      @PathVariable String operation) {

          CartDTO cartDTO = cartService.updateProductQuantityInCart(productId,
                  operation.equalsIgnoreCase("delete") ? -1 : 1);

          return new ResponseEntity<CartDTO>(cartDTO, HttpStatus.OK);
     }

     @Operation(summary = "Remove product from cart")
     @DeleteMapping("/carts/{cartId}/product/{productId}")
     public ResponseEntity<String> deleteProductFromCart(@PathVariable Long cartId,
                                                         @PathVariable Long productId) {
          String status = cartService.deleteProductFromCart(cartId, productId);

          return new ResponseEntity<String>(status, HttpStatus.OK);
     }

}

