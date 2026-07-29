package difabelzone.backend.service.impl;

import difabelzone.backend.exception.APIException;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.entity.Cart;
import difabelzone.backend.entity.Category;
import difabelzone.backend.entity.Product;
import difabelzone.backend.dto.response.CartDTO;
import difabelzone.backend.dto.response.ProductDTO;
import difabelzone.backend.dto.response.AccessibilityAttributeDTO;
import difabelzone.backend.dto.response.ProductResponse;
import difabelzone.backend.repository.CartRepository;
import difabelzone.backend.repository.CategoryRepository;
import difabelzone.backend.repository.ProductRepository;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;
import difabelzone.backend.service.ProductService;
import difabelzone.backend.service.CartService;
import difabelzone.backend.service.FileService;
import difabelzone.backend.service.ReviewService;

@Service
public class ProductServiceImpl implements ProductService {

     private final CartRepository cartRepository;
      private final CartService cartService;
      private final ReviewService reviewService;
      private final ProductRepository productRepository;
     private final CategoryRepository categoryRepository;
     private final ModelMapper modelMapper;
     private final FileService fileService;

     @Value("${spring.application.file.images.photos-output-path}")
     private String path;

     @Value("${spring.application.image.base.url}")
     private String imageBaseUrl;

      public ProductServiceImpl(CartRepository cartRepository, CartService cartService, ReviewService reviewService, ProductRepository productRepository, CategoryRepository categoryRepository, ModelMapper modelMapper, FileService fileService) {
           this.cartRepository = cartRepository;
           this.cartService = cartService;
           this.reviewService = reviewService;
           this.productRepository = productRepository;
           this.categoryRepository = categoryRepository;
           this.modelMapper = modelMapper;
           this.fileService = fileService;
      }

      @Cacheable(value = "productById", key = "#productId")
      @Override
      public ProductDTO getProductById(Long productId) {
           Product product = productRepository.findById(productId)
                   .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));
           ProductDTO dto = modelMapper.map(product, ProductDTO.class);
           if (product.getUser() != null) {
               dto.setSellerId(product.getUser().getUserId());
               dto.setSellerName(product.getUser().getUserName());
               dto.setSellerIsDisabilityOwned(product.getUser().getIsDisabilityOwned());
               dto.setSellerDisabilityDescription(product.getUser().getDisabilityDescription());
           }
           return dto;
      }

     @CacheEvict(value = {"products", "productById"}, allEntries = true)
     @Override
     public ProductDTO addProduct(Long categoryId, ProductDTO productDTO) {
          Category category = categoryRepository.findById(categoryId)
                  .orElseThrow(() ->
                          new ResourceNotFoundException("Category", "categoryId", categoryId));

          boolean isProductNotPresent = true;

          List<Product> products = category.getProducts();
          for (Product value : products) {
               if (value.getProductName().equals(productDTO.getProductName())) {
                    isProductNotPresent = false;
                    break;
               }
          }

          if (isProductNotPresent) {
               Product product = modelMapper.map(productDTO, Product.class);
               product.setImage("default.png");
               product.setCategory(category);
                BigDecimal specialPrice = product.getPrice().subtract(product.getDiscount());
               product.setSpecialPrice(specialPrice);
               Product savedProduct = productRepository.save(product);
               return modelMapper.map(savedProduct, ProductDTO.class);
          } else {
               throw new APIException("Product already exist!!");
          }
     }

     private String constructImageUrl(String imageName) {
          return imageBaseUrl.endsWith("/") ? imageBaseUrl + imageName : imageBaseUrl + "/" + imageName;
     }

      @Override
      public ProductResponse getAllProducts(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder, String keyword, String category, Double minPrice, Double maxPrice, Boolean inStock, List<String> accessibility, Double minAccessibilityScore) {
           String effectiveSortBy = "accessibilityScore".equals(sortBy) ? "productId" : sortBy;
           Sort sortByAndOrder = sortOrder.equalsIgnoreCase("asc")
                   ? Sort.by(effectiveSortBy).ascending()
                   : Sort.by(effectiveSortBy).descending();

           Pageable pageDetails = PageRequest.of(pageNumber, pageSize, sortByAndOrder);
           Specification<Product> spec = Specification.where(null);
           if (keyword != null && !keyword.isEmpty()) {
                spec = spec.and((root, query, criteriaBuilder) ->
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("productName")), "%" + keyword.toLowerCase() + "%"));
           }

           if (category != null && !category.isEmpty()) {
                spec = spec.and((root, query, criteriaBuilder) ->
                        criteriaBuilder.like(root.get("category").get("categoryName"), category));
           }

           if (minPrice != null) {
                BigDecimal minPriceBD = BigDecimal.valueOf(minPrice);
                spec = spec.and((root, query, criteriaBuilder) ->
                        criteriaBuilder.greaterThanOrEqualTo(root.get("specialPrice"), minPriceBD));
           }

           if (maxPrice != null) {
                BigDecimal maxPriceBD = BigDecimal.valueOf(maxPrice);
                spec = spec.and((root, query, criteriaBuilder) ->
                        criteriaBuilder.lessThanOrEqualTo(root.get("specialPrice"), maxPriceBD));
           }

            if (inStock != null && inStock) {
                 spec = spec.and((root, query, criteriaBuilder) ->
                         criteriaBuilder.greaterThan(root.get("quantity"), 0));
            }

            if (accessibility != null && !accessibility.isEmpty()) {
                 spec = spec.and((root, query, criteriaBuilder) -> {
                     query.distinct(true);
                     var join = root.join("accessibilityAttributes");
                     return join.get("name").in(accessibility);
                 });
            }

            Page<Product> pageProducts = productRepository.findAll(spec, pageDetails);

           List<Product> products = pageProducts.getContent();

            List<ProductDTO> productDTOS = products.stream()
                    .map(product -> {
                         ProductDTO productDTO = modelMapper.map(product, ProductDTO.class);
                         productDTO.setImage(constructImageUrl(product.getImage()));
                         productDTO.setAccessibilityAttributes(
                             product.getAccessibilityAttributes().stream()
                                 .map(attr -> modelMapper.map(attr, AccessibilityAttributeDTO.class))
                                 .toList()
                         );
                         productDTO.setAverageAccessibilityScore(
                             reviewService.getAverageAccessibilityScore(product.getProductId())
                         );
                         if (product.getUser() != null) {
                             productDTO.setSellerId(product.getUser().getUserId());
                             productDTO.setSellerName(product.getUser().getUserName());
                             productDTO.setSellerIsDisabilityOwned(product.getUser().getIsDisabilityOwned());
                             productDTO.setSellerDisabilityDescription(product.getUser().getDisabilityDescription());
                         }
                         return productDTO;
                    })
                    .toList();

            if (minAccessibilityScore != null) {
                productDTOS = productDTOS.stream()
                    .filter(dto -> dto.getAverageAccessibilityScore() >= minAccessibilityScore)
                    .toList();
            }

            if ("accessibilityScore".equals(sortBy)) {
                java.util.Comparator<ProductDTO> comp = java.util.Comparator.comparing(ProductDTO::getAverageAccessibilityScore);
                if ("desc".equalsIgnoreCase(sortOrder)) {
                    comp = comp.reversed();
                }
                productDTOS = productDTOS.stream().sorted(comp).toList();
            }

           ProductResponse productResponse = new ProductResponse();
           productResponse.setContent(productDTOS);
           productResponse.setPageNumber(pageProducts.getNumber());
           productResponse.setPageSize(pageProducts.getSize());
           productResponse.setTotalElements(pageProducts.getTotalElements());
           productResponse.setTotalPages(pageProducts.getTotalPages());
           productResponse.setLastPage(pageProducts.isLast());
           return productResponse;
      }


     @Override
     public ProductResponse searchProductByCategory(Long categoryId, Integer pageNumber, Integer pageSize, String sortBy, String sortOrder) {
          Category category = categoryRepository.findById(categoryId)
                  .orElseThrow(() ->
                          new ResourceNotFoundException("Category", "categoryId", categoryId));

          Sort sortByAndOrder = sortOrder.equalsIgnoreCase("asc")
                  ? Sort.by(sortBy).ascending()
                  : Sort.by(sortBy).descending();

          Pageable pageDetails = PageRequest.of(pageNumber, pageSize, sortByAndOrder);
          Page<Product> pageProducts = productRepository.findByCategoryOrderByPriceAsc(category, pageDetails);

          List<Product> products = pageProducts.getContent();

          if(products.isEmpty()){
               throw new APIException(category.getCategoryName() + " category does not have any products");
          }

          List<ProductDTO> productDTOS = products.stream()
                  .map(product -> modelMapper.map(product, ProductDTO.class))
                  .toList();

          ProductResponse productResponse = new ProductResponse();
          productResponse.setContent(productDTOS);
          productResponse.setPageNumber(pageProducts.getNumber());
          productResponse.setPageSize(pageProducts.getSize());
          productResponse.setTotalElements(pageProducts.getTotalElements());
          productResponse.setTotalPages(pageProducts.getTotalPages());
          productResponse.setLastPage(pageProducts.isLast());
          return productResponse;
     }



     @Override
     public ProductResponse searchProductByKeyword(String keyword, Integer pageNumber, Integer pageSize, String sortBy, String sortOrder) {
          Sort sortByAndOrder = sortOrder.equalsIgnoreCase("asc")
                  ? Sort.by(sortBy).ascending()
                  : Sort.by(sortBy).descending();

          Pageable pageDetails = PageRequest.of(pageNumber, pageSize, sortByAndOrder);
          Page<Product> pageProducts = productRepository.findByProductNameLikeIgnoreCase('%' + keyword + '%', pageDetails);

          List<Product> products = pageProducts.getContent();
          List<ProductDTO> productDTOS = products.stream()
                  .map(product -> modelMapper.map(product, ProductDTO.class))
                  .toList();

          if(products.isEmpty()){
               throw new APIException("Products not found with keyword: " + keyword);
          }

          ProductResponse productResponse = new ProductResponse();
          productResponse.setContent(productDTOS);
          productResponse.setPageNumber(pageProducts.getNumber());
          productResponse.setPageSize(pageProducts.getSize());
          productResponse.setTotalElements(pageProducts.getTotalElements());
          productResponse.setTotalPages(pageProducts.getTotalPages());
          productResponse.setLastPage(pageProducts.isLast());
          return productResponse;
     }


     @CacheEvict(value = {"products", "productById"}, allEntries = true)
     @Override
     public ProductDTO updateProduct(ProductDTO productDTO, Long productId) {
          Product productFromDb = productRepository.findById(productId)
                  .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));

          Product product = modelMapper.map(productDTO, Product.class);

          productFromDb.setProductName(product.getProductName());
          productFromDb.setDescription(product.getDescription());
          productFromDb.setQuantity(product.getQuantity());
          productFromDb.setDiscount(product.getDiscount());
          productFromDb.setPrice(product.getPrice());
          productFromDb.setSpecialPrice(product.getPrice().subtract(product.getDiscount()));

          Product savedProduct = productRepository.save(productFromDb);

          List<Cart> carts = cartRepository.findCartsByProductId(productId);

          List<CartDTO> cartDTOs = carts.stream().map(cart -> {
               CartDTO cartDTO = modelMapper.map(cart, CartDTO.class);

               List<ProductDTO> products = cart.getCartItems().stream()
                       .map(p -> modelMapper.map(p.getProduct(), ProductDTO.class)).collect(Collectors.toList());

               cartDTO.setProducts(products);

               return cartDTO;

          }).collect(Collectors.toList());

          cartDTOs.forEach(cart -> cartService.updateProductInCarts(cart.getCartId(), productId));

          return modelMapper.map(savedProduct, ProductDTO.class);
     }

     @CacheEvict(value = {"products", "productById"}, allEntries = true)
     @Override
     public ProductDTO deleteProduct(Long productId) {
          Product product = productRepository.findById(productId)
                  .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));

          List<Cart> carts = cartRepository.findCartsByProductId(productId);
          carts.forEach(cart -> cartService.deleteProductFromCart(cart.getCartId(), productId));

          productRepository.delete(product);
          return modelMapper.map(product, ProductDTO.class);
     }

     @Override
     public ProductDTO updateProductImage(Long productId, MultipartFile image) throws IOException {
          Product productFromDb = productRepository.findById(productId)
                  .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));

          String fileName = fileService.uploadImage(path, image);
          productFromDb.setImage(fileName);

          Product updatedProduct = productRepository.save(productFromDb);
          return modelMapper.map(updatedProduct, ProductDTO.class);
     }
}
