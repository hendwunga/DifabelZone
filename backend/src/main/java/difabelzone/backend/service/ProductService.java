package difabelzone.backend.service;

import difabelzone.backend.dto.response.ProductDTO;
import difabelzone.backend.dto.response.ProductResponse;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

public interface ProductService {


     ProductDTO getProductById(Long productId);

     ProductDTO addProduct(Long categoryId, ProductDTO productDTO);

      ProductResponse getAllProducts(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder, String keyword, String category, Long categoryId, Long sellerId, Double minPrice, Double maxPrice, Boolean inStock, List<String> accessibility, String accessibilityMatch, Double minAccessibilityScore);

     ProductResponse searchProductByCategory(Long categoryId, Integer pageNumber, Integer pageSize, String sortBy, String sortOrder);

     ProductResponse searchProductByKeyword(String keyword, Integer pageNumber, Integer pageSize, String sortBy, String sortOrder);

     ProductDTO updateProduct(ProductDTO productDTO, Long productId);

     ProductDTO deleteProduct(Long productId);

     ProductDTO updateProductImage(Long productId, MultipartFile image) throws IOException;

}
