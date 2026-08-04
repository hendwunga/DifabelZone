package difabelzone.backend.service;

import difabelzone.backend.dto.request.UpdateArtisanProfileDTO;
import difabelzone.backend.dto.response.ArtisanDTO;
import difabelzone.backend.dto.response.PagedResponse;
import difabelzone.backend.dto.response.ProductDTO;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface ArtisanService {

     PagedResponse<ArtisanDTO> getArtisans(int page, int size);

     ArtisanDTO getArtisan(Long userId);

     PagedResponse<ProductDTO> getArtisanProducts(Long userId, int page, int size);

     ArtisanDTO updateProfile(String email, UpdateArtisanProfileDTO updateDTO);

     ArtisanDTO updateProfilePicture(String email, MultipartFile file) throws IOException;
}
