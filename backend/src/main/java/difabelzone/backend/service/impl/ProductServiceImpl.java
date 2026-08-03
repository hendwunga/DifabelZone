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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
      private final FlashSalePriceResolver flashSalePriceResolver;

      @Value("${spring.application.file.images.photos-output-path}")
      private String path;

      @Value("${spring.application.image.base.url}")
      private String imageBaseUrl;

       public ProductServiceImpl(CartRepository cartRepository, CartService cartService, ReviewService reviewService, ProductRepository productRepository, CategoryRepository categoryRepository, ModelMapper modelMapper, FileService fileService, FlashSalePriceResolver flashSalePriceResolver) {
            this.cartRepository = cartRepository;
            this.cartService = cartService;
            this.reviewService = reviewService;
            this.productRepository = productRepository;
            this.categoryRepository = categoryRepository;
            this.modelMapper = modelMapper;
            this.fileService = fileService;
            this.flashSalePriceResolver = flashSalePriceResolver;
       }

      @Cacheable(value = "productById", key = "#productId")
      @Override
      public ProductDTO getProductById(Long productId) {
           Product product = productRepository.findById(productId)
                   .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));
           ProductDTO dto = modelMapper.map(product, ProductDTO.class);
           dto.setAverageAccessibilityScore(reviewService.getAverageAccessibilityScore(product.getProductId()));
           dto.setAverageRating(reviewService.getAverageRating(product.getProductId()));
           dto.setFlashSalePrice(flashSalePriceResolver.activeFlashPrice(product.getProductId()).orElse(null));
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

     private String resolveSortBy(String sortBy) {
          return switch (sortBy) {
               case "productId", "productName", "specialPrice" -> sortBy;
               case "price" -> "specialPrice";
               case "accessibilityScore" -> "productId";
               default -> throw new APIException("Invalid sortBy: " + sortBy
                       + ". Allowed values: productId, productName, specialPrice (or price), accessibilityScore");
          };
     }

      @Override
      public ProductResponse getAllProducts(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder, String keyword, String category, Long categoryId, Long sellerId, Double minPrice, Double maxPrice, Boolean inStock, List<String> accessibility, String accessibilityMatch, Double minAccessibilityScore) {
           String effectiveSortBy = resolveSortBy(sortBy);

           boolean needsAccessibilityPostProcessing = minAccessibilityScore != null || "accessibilityScore".equals(sortBy);
           if (needsAccessibilityPostProcessing) {
                return getAllProductsWithAccessibility(pageNumber, pageSize, sortBy, sortOrder, keyword, category,
                        categoryId, sellerId, minPrice, maxPrice, inStock, accessibility, accessibilityMatch,
                        minAccessibilityScore);
           }

           Sort sortByAndOrder = sortOrder.equalsIgnoreCase("asc")
                   ? Sort.by(effectiveSortBy).ascending()
                   : Sort.by(effectiveSortBy).descending();

           Pageable pageDetails = PageRequest.of(pageNumber, pageSize, sortByAndOrder);
           Specification<Product> spec = buildProductSpec(keyword, category, categoryId, sellerId, minPrice, maxPrice, inStock, accessibility, accessibilityMatch);

           Page<Product> pageProducts = productRepository.findAll(spec, pageDetails);

            List<Product> products = pageProducts.getContent();
            Map<Long, java.util.Optional<BigDecimal>> flashPrices = flashSalePriceResolver
                    .activeFlashPricesFor(products.stream().map(Product::getProductId).toList());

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
                         productDTO.setAverageRating(
                             reviewService.getAverageRating(product.getProductId())
                         );
                         productDTO.setFlashSalePrice(
                             flashPrices.getOrDefault(product.getProductId(), java.util.Optional.empty())
                                     .orElse(null)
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

           ProductResponse productResponse = new ProductResponse();
           productResponse.setContent(productDTOS);
           productResponse.setPageNumber(pageProducts.getNumber());
           productResponse.setPageSize(pageProducts.getSize());
           productResponse.setTotalElements(pageProducts.getTotalElements());
           productResponse.setTotalPages(pageProducts.getTotalPages());
           productResponse.setLastPage(pageProducts.isLast());
           return productResponse;
      }

      private Specification<Product> buildProductSpec(String keyword, String category, Long categoryId, Long sellerId,
                                                      Double minPrice, Double maxPrice, Boolean inStock,
                                                      List<String> accessibility, String accessibilityMatch) {
           Specification<Product> spec = Specification.where(null);
           if (keyword != null && !keyword.isEmpty()) {
                String likePattern = "%" + keyword.toLowerCase() + "%";
                spec = spec.and((root, query, criteriaBuilder) ->
                        criteriaBuilder.or(
                                criteriaBuilder.like(criteriaBuilder.lower(root.get("productName")), likePattern),
                                criteriaBuilder.like(criteriaBuilder.lower(root.get("description")), likePattern)
                        ));
           }

           if (category != null && !category.isEmpty()) {
                spec = spec.and((root, query, criteriaBuilder) ->
                        criteriaBuilder.like(root.get("category").get("categoryName"), category));
           }

           if (categoryId != null) {
                spec = spec.and((root, query, criteriaBuilder) ->
                        criteriaBuilder.equal(root.get("category").get("categoryId"), categoryId));
           }

           if (sellerId != null) {
                spec = spec.and((root, query, criteriaBuilder) ->
                        criteriaBuilder.equal(root.get("user").get("userId"), sellerId));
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
                boolean matchAll = "all".equalsIgnoreCase(accessibilityMatch);
                if (matchAll) {
                     spec = spec.and((root, query, criteriaBuilder) -> {
                          query.distinct(true);
                          var predicates = accessibility.stream()
                                  .map(name -> criteriaBuilder.equal(root.join("accessibilityAttributes").get("name"), name))
                                  .toArray(jakarta.persistence.criteria.Predicate[]::new);
                          return criteriaBuilder.and(predicates);
                     });
                } else {
                     spec = spec.and((root, query, criteriaBuilder) -> {
                          query.distinct(true);
                          var join = root.join("accessibilityAttributes");
                          return join.get("name").in(accessibility);
                     });
                }
           }
           return spec;
      }

      private ProductResponse getAllProductsWithAccessibility(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder,
                                                              String keyword, String category, Long categoryId, Long sellerId,
                                                              Double minPrice, Double maxPrice, Boolean inStock,
                                                              List<String> accessibility, String accessibilityMatch,
                                                              Double minAccessibilityScore) {
           if (pageNumber == null || pageNumber < 0) {
                throw new IllegalArgumentException("Page index must not be less than zero");
           }
           if (pageSize == null || pageSize < 1) {
                throw new IllegalArgumentException("Page size must not be less than one");
           }

           Specification<Product> spec = buildProductSpec(keyword, category, categoryId, sellerId,
                   minPrice, maxPrice, inStock, accessibility, accessibilityMatch);
           List<Product> products = productRepository.findAll(spec, Sort.by("productId"));
           List<Long> productIds = products.stream().map(Product::getProductId).toList();

           Map<Long, Double> scoreMap = reviewService.getAverageAccessibilityScores(productIds);
           Map<Long, Double> ratingMap = reviewService.getAverageRatings(productIds);
           Map<Long, BigDecimal> flashPriceMap = new HashMap<>();
           flashSalePriceResolver.activeFlashPricesFor(productIds)
                   .forEach((productId, price) -> flashPriceMap.put(productId, price.orElse(null)));

           List<ProductDTO> productDTOS = products.stream()
                   .map(product -> toProductDTO(product, scoreMap, ratingMap, flashPriceMap))
                   .toList();

           if (minAccessibilityScore != null) {
                productDTOS = productDTOS.stream()
                        .filter(dto -> dto.getAverageAccessibilityScore() >= minAccessibilityScore)
                        .toList();
           }

           Comparator<ProductDTO> comparator = productComparator(sortBy);
           if ("desc".equalsIgnoreCase(sortOrder)) {
                comparator = comparator.reversed();
           }
           productDTOS = productDTOS.stream().sorted(comparator).toList();

           int totalElements = productDTOS.size();
           int totalPages = (int) Math.ceil((double) totalElements / pageSize);
           int fromIndex = Math.min(pageNumber * pageSize, totalElements);
           int toIndex = Math.min(fromIndex + pageSize, totalElements);
           List<ProductDTO> pageContent = totalElements == 0
                   ? List.of()
                   : new ArrayList<>(productDTOS.subList(fromIndex, toIndex));

           ProductResponse productResponse = new ProductResponse();
           productResponse.setContent(pageContent);
           productResponse.setPageNumber(pageNumber);
           productResponse.setPageSize(pageSize);
           productResponse.setTotalElements((long) totalElements);
           productResponse.setTotalPages(totalPages);
           productResponse.setLastPage(pageNumber >= Math.max(totalPages - 1, 0));
           return productResponse;
      }

      private ProductDTO toProductDTO(Product product, Map<Long, Double> scoreMap, Map<Long, Double> ratingMap,
                                      Map<Long, BigDecimal> flashPriceMap) {
           ProductDTO productDTO = modelMapper.map(product, ProductDTO.class);
           productDTO.setImage(constructImageUrl(product.getImage()));
           productDTO.setAccessibilityAttributes(
                   product.getAccessibilityAttributes().stream()
                           .map(attr -> modelMapper.map(attr, AccessibilityAttributeDTO.class))
                           .toList()
           );
           productDTO.setAverageAccessibilityScore(scoreMap.getOrDefault(product.getProductId(), 0.0));
           productDTO.setAverageRating(ratingMap.getOrDefault(product.getProductId(), 0.0));
           productDTO.setFlashSalePrice(flashPriceMap.get(product.getProductId()));
           if (product.getUser() != null) {
                productDTO.setSellerId(product.getUser().getUserId());
                productDTO.setSellerName(product.getUser().getUserName());
                productDTO.setSellerIsDisabilityOwned(product.getUser().getIsDisabilityOwned());
                productDTO.setSellerDisabilityDescription(product.getUser().getDisabilityDescription());
           }
           return productDTO;
      }

      private Comparator<ProductDTO> productComparator(String sortBy) {
           Comparator<ProductDTO> comparator = switch (sortBy) {
                case "productName" -> Comparator.comparing(ProductDTO::getProductName,
                        Comparator.nullsLast(Comparator.naturalOrder()));
                case "price", "specialPrice" -> Comparator.comparing(ProductDTO::getSpecialPrice,
                        Comparator.nullsLast(Comparator.naturalOrder()));
                case "accessibilityScore" -> Comparator.comparing(ProductDTO::getAverageAccessibilityScore,
                        Comparator.nullsLast(Comparator.naturalOrder()));
                default -> Comparator.comparing(ProductDTO::getProductId,
                        Comparator.nullsLast(Comparator.naturalOrder()));
           };
           return comparator.thenComparing(ProductDTO::getProductId);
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
                  .map(product -> {
                       ProductDTO productDTO = modelMapper.map(product, ProductDTO.class);
                       productDTO.setFlashSalePrice(
                               flashSalePriceResolver.activeFlashPrice(product.getProductId()).orElse(null));
                       return productDTO;
                  })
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
                  .map(product -> {
                       ProductDTO productDTO = modelMapper.map(product, ProductDTO.class);
                       productDTO.setFlashSalePrice(
                               flashSalePriceResolver.activeFlashPrice(product.getProductId()).orElse(null));
                       return productDTO;
                  })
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
