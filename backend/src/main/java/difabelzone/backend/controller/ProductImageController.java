package difabelzone.backend.controller;

import difabelzone.backend.dto.response.ProductImageDTO;
import difabelzone.backend.service.ProductImageService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@Tag(name = "Product Image", description = "Manage product image gallery")
public class ProductImageController {

     private final ProductImageService productImageService;

     public ProductImageController(ProductImageService productImageService) {
          this.productImageService = productImageService;
     }

     @Operation(summary = "Get product images", description = "Get all images for a product (public)")
     @GetMapping("/public/products/{productId}/images")
     public ResponseEntity<List<ProductImageDTO>> getProductImages(@PathVariable Long productId) {
          List<ProductImageDTO> images = productImageService.getProductImages(productId);
          return new ResponseEntity<>(images, HttpStatus.OK);
     }

     @Operation(summary = "Add product image", description = "Upload image to product gallery (Admin only)")
     @PostMapping("/admin/products/{productId}/images")
     public ResponseEntity<ProductImageDTO> addProductImage(@PathVariable Long productId,
                                                            @RequestParam("image") MultipartFile image,
                                                            @RequestParam(value = "isPrimary", defaultValue = "false") boolean isPrimary) throws IOException {
          ProductImageDTO addedImage = productImageService.addProductImage(productId, image, isPrimary);
          return new ResponseEntity<>(addedImage, HttpStatus.CREATED);
     }

     @Operation(summary = "Delete product image")
     @DeleteMapping("/admin/products/images/{imageId}")
     public ResponseEntity<Map<String, String>> deleteProductImage(@PathVariable Long imageId) {
          productImageService.deleteProductImage(imageId);
          return new ResponseEntity<>(Map.of("message", "Image deleted successfully"), HttpStatus.OK);
     }

     @Operation(summary = "Set primary image", description = "Mark an image as the primary product image (Admin only)")
     @PutMapping("/admin/products/{productId}/images/{imageId}/primary")
     public ResponseEntity<Map<String, String>> setPrimaryImage(@PathVariable Long productId,
                                                                @PathVariable Long imageId) {
          productImageService.setPrimaryImage(productId, imageId);
          return new ResponseEntity<>(Map.of("message", "Primary image updated"), HttpStatus.OK);
     }
}
