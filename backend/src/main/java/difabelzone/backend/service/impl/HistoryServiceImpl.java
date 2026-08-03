package difabelzone.backend.service.impl;

import difabelzone.backend.dto.response.ProductDTO;
import difabelzone.backend.dto.response.SearchHistoryDTO;
import difabelzone.backend.entity.Product;
import difabelzone.backend.entity.ProductView;
import difabelzone.backend.entity.SearchHistory;
import difabelzone.backend.entity.User;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.repository.ProductRepository;
import difabelzone.backend.repository.ProductViewRepository;
import difabelzone.backend.repository.SearchHistoryRepository;
import difabelzone.backend.repository.UserRepository;
import difabelzone.backend.service.HistoryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
public class HistoryServiceImpl implements HistoryService {

     private static final int MAX_SEARCH_HISTORY = 20;
     private static final int MAX_VIEW_HISTORY = 30;
     private static final int DEFAULT_RECOMMENDATION_LIMIT = 6;

     private final UserRepository userRepository;
     private final SearchHistoryRepository searchHistoryRepository;
     private final ProductViewRepository productViewRepository;
     private final ProductRepository productRepository;
     private final ProductDTOMapper productDTOMapper;

     public HistoryServiceImpl(UserRepository userRepository, SearchHistoryRepository searchHistoryRepository,
                               ProductViewRepository productViewRepository, ProductRepository productRepository,
                               ProductDTOMapper productDTOMapper) {
          this.userRepository = userRepository;
          this.searchHistoryRepository = searchHistoryRepository;
          this.productViewRepository = productViewRepository;
          this.productRepository = productRepository;
          this.productDTOMapper = productDTOMapper;
     }

     @Override
     @Transactional
     public SearchHistoryDTO recordSearch(String email, String query) {
          if (query == null || query.isBlank()) {
               return null;
          }
          User user = requireUser(email);
          String normalized = query.trim().length() > 120 ? query.trim().substring(0, 120) : query.trim();
          SearchHistory entry = new SearchHistory(user, normalized);
          searchHistoryRepository.save(entry);
          trimSearchHistory(user.getUserId());
          return new SearchHistoryDTO(entry.getSearchId(), normalized, entry.getSearchedAt());
     }

     @Override
     public List<SearchHistoryDTO> getSearchHistory(String email) {
          requireUser(email);
          return searchHistoryRepository.findByUserUserIdOrderBySearchedAtDesc(
                          requireUser(email).getUserId()).stream()
                  .map(h -> new SearchHistoryDTO(h.getSearchId(), h.getQuery(), h.getSearchedAt()))
                  .toList();
     }

     @Override
     @Transactional
     public ProductDTO recordProductView(String email, Long productId) {
          User user = requireUser(email);
          Product product = productRepository.findById(productId)
                  .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));

          ProductView view = productViewRepository
                  .findByUserUserIdAndProductProductId(user.getUserId(), productId)
                  .orElseGet(() -> new ProductView(user, product));
          view.setViewedAt(java.time.LocalDateTime.now());
          productViewRepository.save(view);
          trimViewHistory(user.getUserId());
          return productDTOMapper.toDTO(product);
     }

     @Override
     public List<ProductDTO> getViewedProducts(String email) {
          User user = requireUser(email);
          return productViewRepository.findTop30ByUserUserIdOrderByViewedAtDesc(user.getUserId()).stream()
                  .map(ProductView::getProduct)
                  .map(productDTOMapper::toDTO)
                  .toList();
     }

     @Override
     @Transactional
     public void clearHistory(String email) {
          User user = requireUser(email);
          productViewRepository.deleteByUserUserId(user.getUserId());
          searchHistoryRepository.deleteAll(
                  searchHistoryRepository.findByUserUserIdOrderBySearchedAtDesc(user.getUserId()));
     }

     @Override
     public List<ProductDTO> getRecommendations(Long productId, int limit) {
          Product product = productRepository.findById(productId)
                  .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));

          List<String> attributeNames = product.getAccessibilityAttributes().stream()
                  .map(a -> a.getName())
                  .toList();
          if (attributeNames.isEmpty()) {
               return List.of();
          }

          List<Product> similar = productRepository.findSimilarByAccessibility(attributeNames, productId);
          int effectiveLimit = limit > 0 ? Math.min(limit, DEFAULT_RECOMMENDATION_LIMIT) : DEFAULT_RECOMMENDATION_LIMIT;

          return similar.stream()
                  .sorted(Comparator
                          .comparingInt((Product p) -> overlapCount(p, attributeNames)).reversed()
                          .thenComparing(Product::getProductId))
                  .limit(effectiveLimit)
                  .map(productDTOMapper::toDTO)
                  .toList();
     }

     private int overlapCount(Product product, List<String> names) {
          return (int) product.getAccessibilityAttributes().stream()
                  .map(a -> a.getName())
                  .filter(names::contains)
                  .count();
     }

     private void trimSearchHistory(Long userId) {
          List<SearchHistory> all = searchHistoryRepository.findByUserUserIdOrderBySearchedAtDesc(userId);
          if (all.size() > MAX_SEARCH_HISTORY) {
               searchHistoryRepository.deleteAll(all.subList(MAX_SEARCH_HISTORY, all.size()));
          }
     }

     private void trimViewHistory(Long userId) {
          List<ProductView> all = productViewRepository.findByUserUserIdOrderByViewedAtDesc(userId);
          if (all.size() > MAX_VIEW_HISTORY) {
               productViewRepository.deleteAll(all.subList(MAX_VIEW_HISTORY, all.size()));
          }
     }

     private User requireUser(String email) {
          return userRepository.findByEmail(email)
                  .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
     }
}
