package difabelzone.backend.controller;

import difabelzone.backend.config.AppConstants;
import difabelzone.backend.dto.request.CreateDonationWishlistRequest;
import difabelzone.backend.dto.request.DonateRequest;
import difabelzone.backend.dto.response.DonationDTO;
import difabelzone.backend.dto.response.DonationWishlistDTO;
import difabelzone.backend.dto.response.PagedResponse;
import difabelzone.backend.service.DonationWishlistService;
import difabelzone.backend.util.AuthUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@Tag(name = "Donation Wishlist", description = "Public donation wishlists for assistive devices")
public class DonationWishlistController {

    private final DonationWishlistService donationWishlistService;
    private final AuthUtil authUtil;

    public DonationWishlistController(DonationWishlistService donationWishlistService, AuthUtil authUtil) {
        this.donationWishlistService = donationWishlistService;
        this.authUtil = authUtil;
    }

    @Operation(summary = "Create donation wishlist", description = "Create a public wishlist for fundraising (beneficiary)")
    @PostMapping("/users/donation-wishlists")
    public ResponseEntity<DonationWishlistDTO> createWishlist(@Valid @RequestBody CreateDonationWishlistRequest request) {
        Long userId = authUtil.loggedInUserId();
        DonationWishlistDTO dto = donationWishlistService.createWishlist(userId, request);
        return new ResponseEntity<>(dto, HttpStatus.CREATED);
    }

    @Operation(summary = "Get all donation wishlists", description = "Public endpoint to browse donation campaigns")
    @GetMapping("/public/donation-wishlists")
    public ResponseEntity<PagedResponse<DonationWishlistDTO>> getAllWishlists(
            @RequestParam(defaultValue = AppConstants.PAGE_NUMBER) int page,
            @RequestParam(defaultValue = AppConstants.PAGE_SIZE) int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortOrder,
            @RequestParam(required = false) String status) {
        PagedResponse<DonationWishlistDTO> result = donationWishlistService.getAllWishlists(page, size, sortBy, sortOrder, status);
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "Get donation wishlist by ID")
    @GetMapping("/public/donation-wishlists/{wishlistId}")
    public ResponseEntity<DonationWishlistDTO> getWishlistById(@PathVariable Long wishlistId) {
        DonationWishlistDTO dto = donationWishlistService.getWishlistById(wishlistId);
        return ResponseEntity.ok(dto);
    }

    @Operation(summary = "Get my donation wishlists", description = "Get the authenticated user's wishlists")
    @GetMapping("/users/donation-wishlists")
    public ResponseEntity<List<DonationWishlistDTO>> getMyWishlists() {
        Long userId = authUtil.loggedInUserId();
        List<DonationWishlistDTO> wishlists = donationWishlistService.getUserWishlists(userId);
        return ResponseEntity.ok(wishlists);
    }

    @Operation(summary = "Update donation wishlist")
    @PutMapping("/users/donation-wishlists/{wishlistId}")
    public ResponseEntity<DonationWishlistDTO> updateWishlist(@PathVariable Long wishlistId,
                                                              @Valid @RequestBody CreateDonationWishlistRequest request) {
        Long userId = authUtil.loggedInUserId();
        DonationWishlistDTO dto = donationWishlistService.updateWishlist(wishlistId, userId, request);
        return ResponseEntity.ok(dto);
    }

    @Operation(summary = "Delete donation wishlist")
    @DeleteMapping("/users/donation-wishlists/{wishlistId}")
    public ResponseEntity<Map<String, String>> deleteWishlist(@PathVariable Long wishlistId) {
        Long userId = authUtil.loggedInUserId();
        donationWishlistService.deleteWishlist(wishlistId, userId);
        return ResponseEntity.ok(Map.of("message", "Wishlist deleted"));
    }

    @Operation(summary = "Donate to a wishlist", description = "Donate money to a fundraising campaign")
    @PostMapping("/users/donation-wishlists/{wishlistId}/donate")
    public ResponseEntity<DonationDTO> donate(@PathVariable Long wishlistId,
                                              @Valid @RequestBody DonateRequest request) {
        Long donorId = authUtil.loggedInUserId();
        DonationDTO dto = donationWishlistService.donate(wishlistId, donorId, request);
        return new ResponseEntity<>(dto, HttpStatus.CREATED);
    }

    @Operation(summary = "Get donations for a wishlist")
    @GetMapping("/public/donation-wishlists/{wishlistId}/donations")
    public ResponseEntity<PagedResponse<DonationDTO>> getDonations(@PathVariable Long wishlistId,
                                                                    @RequestParam(defaultValue = AppConstants.PAGE_NUMBER) int page,
                                                                    @RequestParam(defaultValue = AppConstants.PAGE_SIZE) int size) {
        PagedResponse<DonationDTO> result = donationWishlistService.getDonationsForWishlist(wishlistId, page, size);
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "Get my donations", description = "Get all donations made by the authenticated user")
    @GetMapping("/users/donations")
    public ResponseEntity<List<DonationDTO>> getMyDonations() {
        Long donorId = authUtil.loggedInUserId();
        List<DonationDTO> donations = donationWishlistService.getUserDonations(donorId);
        return ResponseEntity.ok(donations);
    }

    @Operation(summary = "Close wishlist", description = "Mark wishlist as closed (owner only)")
    @PutMapping("/users/donation-wishlists/{wishlistId}/close")
    public ResponseEntity<Map<String, String>> closeWishlist(@PathVariable Long wishlistId) {
        Long userId = authUtil.loggedInUserId();
        donationWishlistService.closeWishlist(wishlistId, userId);
        return ResponseEntity.ok(Map.of("message", "Wishlist closed"));
    }
}
