package difabelzone.backend.service;

import difabelzone.backend.dto.response.ProductImageDTO;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

public interface ProductImageService {
     List<ProductImageDTO> getProductImages(Long productId);
     ProductImageDTO addProductImage(Long productId, MultipartFile image, boolean isPrimary) throws IOException;
     void deleteProductImage(Long imageId);
     void setPrimaryImage(Long productId, Long imageId);
}
