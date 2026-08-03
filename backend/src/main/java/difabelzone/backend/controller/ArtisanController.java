package difabelzone.backend.controller;

import difabelzone.backend.config.AppConstants;
import difabelzone.backend.dto.request.UpdateArtisanProfileDTO;
import difabelzone.backend.dto.response.ArtisanDTO;
import difabelzone.backend.dto.response.PagedResponse;
import difabelzone.backend.dto.response.ProductDTO;
import difabelzone.backend.service.ArtisanService;
import difabelzone.backend.util.AuthUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@Tag(name = "Artisan Profile", description = "Public artisan storefront and seller profile management")
public class ArtisanController {

     private final ArtisanService artisanService;
     private final AuthUtil authUtil;

     public ArtisanController(ArtisanService artisanService, AuthUtil authUtil) {
          this.artisanService = artisanService;
          this.authUtil = authUtil;
     }

     @Operation(summary = "List artisans", description = "Paginated list of all sellers (artisans)")
     @GetMapping("/public/artisans")
     public ResponseEntity<PagedResponse<ArtisanDTO>> getArtisans(
             @RequestParam(defaultValue = AppConstants.PAGE_NUMBER) int page,
             @RequestParam(defaultValue = AppConstants.PAGE_SIZE) int size) {
          return ResponseEntity.ok(artisanService.getArtisans(page, size));
     }

     @Operation(summary = "Get artisan profile", description = "Public artisan profile by user ID")
     @GetMapping("/public/artisans/{userId}")
     public ResponseEntity<ArtisanDTO> getArtisan(@PathVariable Long userId) {
          return ResponseEntity.ok(artisanService.getArtisan(userId));
     }

     @Operation(summary = "Get artisan products", description = "Paginated products published by an artisan")
     @GetMapping("/public/artisans/{userId}/products")
     public ResponseEntity<PagedResponse<ProductDTO>> getArtisanProducts(
             @PathVariable Long userId,
             @RequestParam(defaultValue = AppConstants.PAGE_NUMBER) int page,
             @RequestParam(defaultValue = AppConstants.PAGE_SIZE) int size) {
          return ResponseEntity.ok(artisanService.getArtisanProducts(userId, page, size));
     }

     @Operation(summary = "Update my artisan profile", description = "Seller updates own store name, bio, and location")
     @PutMapping("/users/artisan-profile")
     public ResponseEntity<ArtisanDTO> updateProfile(@Valid @RequestBody UpdateArtisanProfileDTO updateDTO) {
          ArtisanDTO dto = artisanService.updateProfile(authUtil.loggedInEmail(), updateDTO);
          return new ResponseEntity<>(dto, HttpStatus.OK);
     }

     @Operation(summary = "Upload profile picture", description = "Seller uploads a profile picture for their artisan profile")
     @PostMapping("/users/artisan-profile/picture")
     public ResponseEntity<ArtisanDTO> updateProfilePicture(@RequestParam("file") MultipartFile file) throws IOException {
          ArtisanDTO dto = artisanService.updateProfilePicture(authUtil.loggedInEmail(), file);
          return new ResponseEntity<>(dto, HttpStatus.OK);
     }
}
