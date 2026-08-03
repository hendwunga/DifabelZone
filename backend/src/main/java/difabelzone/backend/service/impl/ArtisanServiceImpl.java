package difabelzone.backend.service.impl;

import difabelzone.backend.dto.request.UpdateArtisanProfileDTO;
import difabelzone.backend.dto.response.ArtisanDTO;
import difabelzone.backend.dto.response.PagedResponse;
import difabelzone.backend.dto.response.ProductDTO;
import difabelzone.backend.entity.AppRole;
import difabelzone.backend.entity.Product;
import difabelzone.backend.entity.User;
import difabelzone.backend.exception.APIException;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.repository.ProductRepository;
import difabelzone.backend.repository.UserRepository;
import difabelzone.backend.service.ArtisanService;
import difabelzone.backend.service.FileService;
import difabelzone.backend.service.ReviewService;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
public class ArtisanServiceImpl implements ArtisanService {

     private final UserRepository userRepository;
     private final ProductRepository productRepository;
     private final FileService fileService;
     private final ModelMapper modelMapper;
     private final ReviewService reviewService;

     @Value("${spring.application.file.images.photos-output-path}")
     private String imageOutputPath;

     @Value("${spring.application.image.base.url}")
     private String imageBaseUrl;

     public ArtisanServiceImpl(UserRepository userRepository, ProductRepository productRepository,
                               FileService fileService, ModelMapper modelMapper, ReviewService reviewService) {
          this.userRepository = userRepository;
          this.productRepository = productRepository;
          this.fileService = fileService;
          this.modelMapper = modelMapper;
          this.reviewService = reviewService;
     }

     @Override
     public PagedResponse<ArtisanDTO> getArtisans(int page, int size) {
          Pageable pageable = PageRequest.of(page, size);
          Page<User> users = userRepository.findByRoleName(AppRole.ROLE_SELLER, pageable);
          return new PagedResponse<>(
                  users.getContent().stream().map(this::toDTO).toList(),
                  users.getNumber(), users.getSize(),
                  users.getTotalElements(), users.getTotalPages(), users.isLast());
     }

     @Override
     public ArtisanDTO getArtisan(Long userId) {
          User user = userRepository.findById(userId)
                  .orElseThrow(() -> new ResourceNotFoundException("User", "userId", userId));
          return toDTO(user);
     }

     @Override
     public PagedResponse<ProductDTO> getArtisanProducts(Long userId, int page, int size) {
          userRepository.findById(userId)
                  .orElseThrow(() -> new ResourceNotFoundException("User", "userId", userId));
          Pageable pageable = PageRequest.of(page, size);
          Page<Product> products = productRepository.findByUserUserId(userId, pageable);
          return new PagedResponse<>(
                  products.getContent().stream().map(this::toProductDTO).toList(),
                  products.getNumber(), products.getSize(),
                  products.getTotalElements(), products.getTotalPages(), products.isLast());
     }

     @Override
     @Transactional
     public ArtisanDTO updateProfile(String email, UpdateArtisanProfileDTO updateDTO) {
          User user = requireSeller(email);
          if (updateDTO.storeName() != null) {
               user.setStoreName(updateDTO.storeName());
          }
          if (updateDTO.bio() != null) {
               user.setBio(updateDTO.bio());
          }
          if (updateDTO.location() != null) {
               user.setLocation(updateDTO.location());
          }
          userRepository.save(user);
          return toDTO(user);
     }

     @Override
     @Transactional
     public ArtisanDTO updateProfilePicture(String email, MultipartFile file) throws IOException {
          User user = requireSeller(email);
          String fileName = fileService.uploadImage(imageOutputPath + "artisan-profiles", file);
          String pictureUrl = imageBaseUrl.endsWith("/") ? imageBaseUrl + "artisan-profiles/" + fileName
                  : imageBaseUrl + "/artisan-profiles/" + fileName;
          user.setProfilePicture(pictureUrl);
          userRepository.save(user);
          return toDTO(user);
     }

     private User requireSeller(String email) {
          User user = userRepository.findByEmail(email)
                  .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
          boolean isSeller = user.getRoles().stream().anyMatch(role -> role.getRoleName() == AppRole.ROLE_SELLER);
          if (!isSeller) {
               throw new APIException("Only sellers can manage an artisan profile");
          }
          return user;
     }

     private ArtisanDTO toDTO(User user) {
          long productCount = productRepository.countByUserUserId(user.getUserId());
          boolean verified = Boolean.TRUE.equals(user.getIsDisabilityOwned()) && user.getBadgeVerifiedAt() != null;
          return new ArtisanDTO(
                  user.getUserId(),
                  user.getUserName(),
                  user.getStoreName(),
                  user.getBio(),
                  user.getProfilePicture(),
                  user.getLocation(),
                  verified,
                  verified ? user.getDisabilityDescription() : null,
                  verified ? user.getBadgeVerifiedAt() : null,
                  productCount
          );
     }

     private ProductDTO toProductDTO(Product product) {
          ProductDTO dto = modelMapper.map(product, ProductDTO.class);
          dto.setAverageAccessibilityScore(reviewService.getAverageAccessibilityScore(product.getProductId()));
          dto.setAverageRating(reviewService.getAverageRating(product.getProductId()));
          if (product.getUser() != null) {
               dto.setSellerId(product.getUser().getUserId());
               dto.setSellerName(product.getUser().getUserName());
               dto.setSellerIsDisabilityOwned(product.getUser().getIsDisabilityOwned());
               dto.setSellerDisabilityDescription(product.getUser().getDisabilityDescription());
          }
          return dto;
     }
}
