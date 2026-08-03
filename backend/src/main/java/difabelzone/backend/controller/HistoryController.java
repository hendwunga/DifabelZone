package difabelzone.backend.controller;

import difabelzone.backend.dto.request.SearchQueryRequest;
import difabelzone.backend.dto.response.ProductDTO;
import difabelzone.backend.dto.response.SearchHistoryDTO;
import difabelzone.backend.service.HistoryService;
import difabelzone.backend.util.AuthUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Tag(name = "History & Recommendations", description = "Search history, recently viewed products, and accessibility-based recommendations")
public class HistoryController {

     private final HistoryService historyService;
     private final AuthUtil authUtil;

     public HistoryController(HistoryService historyService, AuthUtil authUtil) {
          this.historyService = historyService;
          this.authUtil = authUtil;
     }

     @Operation(summary = "Record a search", description = "Save a search query to the user's history")
     @PostMapping("/users/history/search")
     public ResponseEntity<SearchHistoryDTO> recordSearch(@RequestBody SearchQueryRequest request) {
          SearchHistoryDTO entry = historyService.recordSearch(authUtil.loggedInEmail(), request.query());
          return new ResponseEntity<>(entry, HttpStatus.CREATED);
     }

     @Operation(summary = "Get my search history", description = "Most recent saved search queries")
     @GetMapping("/users/history/search")
     public ResponseEntity<List<SearchHistoryDTO>> getSearchHistory() {
          return ResponseEntity.ok(historyService.getSearchHistory(authUtil.loggedInEmail()));
     }

     @Operation(summary = "Record a product view", description = "Record that the user viewed a product (used for recommendations)")
     @PostMapping("/users/history/products/{productId}/view")
     public ResponseEntity<ProductDTO> recordProductView(@PathVariable Long productId) {
          ProductDTO dto = historyService.recordProductView(authUtil.loggedInEmail(), productId);
          return new ResponseEntity<>(dto, HttpStatus.CREATED);
     }

     @Operation(summary = "Get recently viewed products", description = "Most recently viewed products with full details")
     @GetMapping("/users/history/products")
     public ResponseEntity<List<ProductDTO>> getViewedProducts() {
          return ResponseEntity.ok(historyService.getViewedProducts(authUtil.loggedInEmail()));
     }

     @Operation(summary = "Clear my history", description = "Delete all search and view history for the user")
     @DeleteMapping("/users/history")
     public ResponseEntity<Void> clearHistory() {
          historyService.clearHistory(authUtil.loggedInEmail());
          return ResponseEntity.noContent().build();
     }

     @Operation(summary = "Similar product recommendations", description = "Products sharing accessibility attributes with the given product (public)")
     @GetMapping("/public/products/{productId}/recommendations")
     public ResponseEntity<List<ProductDTO>> getRecommendations(@PathVariable Long productId,
                                                                @RequestParam(defaultValue = "6") int limit) {
          return ResponseEntity.ok(historyService.getRecommendations(productId, limit));
     }
}
