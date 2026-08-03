package difabelzone.backend.service;

import difabelzone.backend.dto.response.ProductDTO;
import difabelzone.backend.dto.response.SearchHistoryDTO;

import java.util.List;

public interface HistoryService {

     SearchHistoryDTO recordSearch(String email, String query);

     List<SearchHistoryDTO> getSearchHistory(String email);

     ProductDTO recordProductView(String email, Long productId);

     List<ProductDTO> getViewedProducts(String email);

     void clearHistory(String email);

     List<ProductDTO> getRecommendations(Long productId, int limit);
}
