package difabelzone.backend.service.impl;

import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.entity.Product;
import difabelzone.backend.entity.ProductImage;
import difabelzone.backend.dto.response.ProductImageDTO;
import difabelzone.backend.repository.ProductImageRepository;
import difabelzone.backend.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;
import difabelzone.backend.service.ProductImageService;

@Service
public class ProductImageServiceImpl implements ProductImageService {

     private final ProductImageRepository productImageRepository;
     private final ProductRepository productRepository;

     @Value("${spring.application.file.images.photos-output-path}")
     private String path;

     public ProductImageServiceImpl(ProductImageRepository productImageRepository, ProductRepository productRepository) {
          this.productImageRepository = productImageRepository;
          this.productRepository = productRepository;
     }

     @Override
     public List<ProductImageDTO> getProductImages(Long productId) {
          List<ProductImage> images = productImageRepository.findByProductProductId(productId);
          return images.stream()
                  .map(img -> new ProductImageDTO(img.getImageId(), img.getImageName(), img.isPrimary()))
                  .toList();
     }

     @Override
     public ProductImageDTO addProductImage(Long productId, MultipartFile image, boolean isPrimary) throws IOException {
          Product product = productRepository.findById(productId)
                  .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));

          String originalFileName = image.getOriginalFilename();
          String randomId = UUID.randomUUID().toString();
          String fileName = randomId.concat(originalFileName.substring(originalFileName.lastIndexOf('.')));
          String filePath = path + File.separator + fileName;

          File folder = new File(path);
          if (!folder.exists()) folder.mkdir();

          Files.copy(image.getInputStream(), Paths.get(filePath));

          if (isPrimary) {
               List<ProductImage> existingImages = productImageRepository.findByProductProductId(productId);
               existingImages.forEach(img -> img.setPrimary(false));
               productImageRepository.saveAll(existingImages);
          }

          ProductImage productImage = new ProductImage();
          productImage.setProduct(product);
          productImage.setImageName(fileName);
          productImage.setPrimary(isPrimary);

          ProductImage saved = productImageRepository.save(productImage);
          return new ProductImageDTO(saved.getImageId(), saved.getImageName(), saved.isPrimary());
     }

     @Override
     public void deleteProductImage(Long imageId) {
          ProductImage image = productImageRepository.findById(imageId)
                  .orElseThrow(() -> new ResourceNotFoundException("ProductImage", "imageId", imageId));
          productImageRepository.delete(image);
     }

     @Override
     public void setPrimaryImage(Long productId, Long imageId) {
          List<ProductImage> images = productImageRepository.findByProductProductId(productId);
          images.forEach(img -> img.setPrimary(img.getImageId().equals(imageId)));
          productImageRepository.saveAll(images);
     }
}
