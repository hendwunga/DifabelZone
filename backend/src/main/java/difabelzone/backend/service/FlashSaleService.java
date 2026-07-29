package difabelzone.backend.service;

import difabelzone.backend.dto.response.FlashSaleDTO;

import java.util.List;

public interface FlashSaleService {
     FlashSaleDTO createFlashSale(FlashSaleDTO flashSaleDTO);
     List<FlashSaleDTO> getActiveFlashSales();
     void deleteFlashSale(Long flashSaleId);
}
