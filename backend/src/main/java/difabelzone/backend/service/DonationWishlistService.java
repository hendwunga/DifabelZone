package difabelzone.backend.service;

import difabelzone.backend.dto.request.CreateDonationWishlistRequest;
import difabelzone.backend.dto.request.DonateRequest;
import difabelzone.backend.dto.response.DonationDTO;
import difabelzone.backend.dto.response.DonationWishlistDTO;
import difabelzone.backend.dto.response.PagedResponse;

import java.util.List;

public interface DonationWishlistService {
    DonationWishlistDTO createWishlist(Long userId, CreateDonationWishlistRequest request);
    PagedResponse<DonationWishlistDTO> getAllWishlists(int page, int size, String sortBy, String sortOrder, String status);
    DonationWishlistDTO getWishlistById(Long wishlistId);
    List<DonationWishlistDTO> getUserWishlists(Long userId);
    DonationWishlistDTO updateWishlist(Long wishlistId, Long userId, CreateDonationWishlistRequest request);
    void deleteWishlist(Long wishlistId, Long userId);
    DonationDTO donate(Long wishlistId, Long donorId, DonateRequest request);
    PagedResponse<DonationDTO> getDonationsForWishlist(Long wishlistId, int page, int size);
    List<DonationDTO> getUserDonations(Long donorId);
    void closeWishlist(Long wishlistId, Long userId);
}
