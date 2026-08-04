package difabelzone.backend.controller;

import difabelzone.backend.config.AppConstants;
import difabelzone.backend.dto.response.ProductDTO;
import difabelzone.backend.dto.response.ProductResponse;
import difabelzone.backend.service.HistoryService;
import difabelzone.backend.service.ProductService;
import difabelzone.backend.util.AuthUtil;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@Tag(name = "Product", description = "Product CRUD and search operations")
public class ProductController {

     private final ProductService productService;
     private final HistoryService historyService;
     private final AuthUtil authUtil;

     public ProductController(ProductService productService, HistoryService historyService, AuthUtil authUtil) {
          this.productService = productService;
          this.historyService = historyService;
          this.authUtil = authUtil;
     }

     @Operation(summary = "Create product", description = "Add a new product to a category (Admin only)")
     @PostMapping("/admin/categories/{categoryId}/products")
     public ResponseEntity<ProductDTO> addProduct(@Valid @RequestBody ProductDTO productDTO,
                                                  @PathVariable Long categoryId){
          ProductDTO savedProductDTO = productService.addProduct(categoryId, productDTO);
          return new ResponseEntity<>(savedProductDTO, HttpStatus.CREATED);
     }

     @Operation(summary = "Get product by ID")
     @GetMapping("/public/products/{productId}")
     public ResponseEntity<ProductDTO> getProductById(@PathVariable Long productId) {
          ProductDTO productDTO = productService.getProductById(productId);
          if (authUtil.loggedInEmail() != null) {
               historyService.recordProductView(authUtil.loggedInEmail(), productId);
          }
          return new ResponseEntity<>(productDTO, HttpStatus.OK);
     }

     @Operation(summary = "Get all products", description = "Public paginated product listing with optional filters")
     @GetMapping("/public/products")
     public ResponseEntity<ProductResponse> getAllProducts(
             @RequestParam(name = "keyword", required = false) String keyword,
             @RequestParam(name = "category", required = false) String category,
             @RequestParam(name = "categoryId", required = false) Long categoryId,
             @RequestParam(name = "sellerId", required = false) Long sellerId,
             @RequestParam(name = "pageNumber", defaultValue = AppConstants.PAGE_NUMBER, required = false) Integer pageNumber,
             @RequestParam(name = "pageSize", defaultValue = AppConstants.PAGE_SIZE, required = false) Integer pageSize,
             @RequestParam(name = "sortBy", defaultValue = AppConstants.SORT_PRODUCTS_BY, required = false) String sortBy,
             @RequestParam(name = "sortOrder", defaultValue = AppConstants.SORT_DIR, required = false) String sortOrder,
             @RequestParam(name = "minPrice", required = false) Double minPrice,
             @RequestParam(name = "maxPrice", required = false) Double maxPrice,
              @RequestParam(name = "inStock", required = false) Boolean inStock,
               @RequestParam(name = "accessibility", required = false) List<String> accessibility,
               @RequestParam(name = "accessibilityMatch", defaultValue = "any", required = false) String accessibilityMatch,
               @RequestParam(name = "minAccessibilityScore", required = false) Double minAccessibilityScore
      ){
            ProductResponse productResponse = productService.getAllProducts(pageNumber, pageSize, sortBy, sortOrder, keyword, category, categoryId, sellerId, minPrice, maxPrice, inStock, accessibility, accessibilityMatch, minAccessibilityScore);
           return new ResponseEntity<>(productResponse,HttpStatus.OK);
     }


     @Operation(summary = "Get products by category")
     @GetMapping("/public/categories/{categoryId}/products")
     public ResponseEntity<ProductResponse> getProductsByCategory(@PathVariable Long categoryId,
                                                                  @RequestParam(name = "pageNumber", defaultValue = AppConstants.PAGE_NUMBER, required = false) Integer pageNumber,
                                                                  @RequestParam(name = "pageSize", defaultValue = AppConstants.PAGE_SIZE, required = false) Integer pageSize,
                                                                  @RequestParam(name = "sortBy", defaultValue = AppConstants.SORT_PRODUCTS_BY, required = false) String sortBy,
                                                                  @RequestParam(name = "sortOrder", defaultValue = AppConstants.SORT_DIR, required = false) String sortOrder){
          ProductResponse productResponse = productService.searchProductByCategory(categoryId, pageNumber, pageSize, sortBy, sortOrder);
          return new ResponseEntity<>(productResponse, HttpStatus.OK);
     }

     @Operation(summary = "Search products by keyword")
     @GetMapping("/public/products/keyword/{keyword}")
     public ResponseEntity<ProductResponse> getProductsByKeyword(@PathVariable String keyword,
                                                                 @RequestParam(name = "pageNumber", defaultValue = AppConstants.PAGE_NUMBER, required = false) Integer pageNumber,
                                                                 @RequestParam(name = "pageSize", defaultValue = AppConstants.PAGE_SIZE, required = false) Integer pageSize,
                                                                 @RequestParam(name = "sortBy", defaultValue = AppConstants.SORT_PRODUCTS_BY, required = false) String sortBy,
                                                                 @RequestParam(name = "sortOrder", defaultValue = AppConstants.SORT_DIR, required = false) String sortOrder){
          ProductResponse productResponse = productService.searchProductByKeyword(keyword, pageNumber, pageSize, sortBy, sortOrder);
          if (authUtil.loggedInEmail() != null) {
               historyService.recordSearch(authUtil.loggedInEmail(), keyword);
          }
          return new ResponseEntity<>(productResponse, HttpStatus.FOUND);
     }

     @Operation(summary = "Update product", description = "Update product details (Admin only)")
     @PutMapping("/admin/products/{productId}")
     public ResponseEntity<ProductDTO> updateProduct(@Valid @RequestBody ProductDTO productDTO,
                                                     @PathVariable Long productId){
          ProductDTO updatedProductDTO = productService.updateProduct(productDTO, productId);
          return new ResponseEntity<>(updatedProductDTO, HttpStatus.OK);
     }
     @Operation(summary = "Delete product", description = "Delete a product (Admin only)")
     @DeleteMapping("/admin/products/{productId}")
     public ResponseEntity<ProductDTO> deleteProduct(@PathVariable Long productId){
          ProductDTO deletedProduct = productService.deleteProduct(productId);
          return new ResponseEntity<>(deletedProduct, HttpStatus.OK);
     }

     @Operation(summary = "Update product image")
     @PutMapping("/products/{productId}/image")
     public ResponseEntity<ProductDTO> updateProductImage(@PathVariable Long productId,
                                                          @RequestParam("image")MultipartFile image) throws IOException {
          ProductDTO updatedProduct = productService.updateProductImage(productId, image);
          return new ResponseEntity<>(updatedProduct, HttpStatus.OK);
     }


}
