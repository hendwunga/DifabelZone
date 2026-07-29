package difabelzone.backend.controller;

import difabelzone.backend.dto.response.FlashSaleDTO;
import difabelzone.backend.service.FlashSaleService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@Tag(name = "Flash Sale", description = "Flash sale management")
public class FlashSaleController {

     private final FlashSaleService flashSaleService;

     public FlashSaleController(FlashSaleService flashSaleService) {
          this.flashSaleService = flashSaleService;
     }

     @Operation(summary = "Create flash sale", description = "Create a new flash sale (Admin only)")
     @PostMapping("/admin/flash-sales")
     public ResponseEntity<FlashSaleDTO> createFlashSale(@RequestBody FlashSaleDTO flashSaleDTO) {
          FlashSaleDTO created = flashSaleService.createFlashSale(flashSaleDTO);
          return new ResponseEntity<>(created, HttpStatus.CREATED);
     }

     @Operation(summary = "Get active flash sales", description = "Get all currently active flash sales (public)")
     @GetMapping("/public/flash-sales")
     public ResponseEntity<List<FlashSaleDTO>> getActiveFlashSales() {
          List<FlashSaleDTO> sales = flashSaleService.getActiveFlashSales();
          return new ResponseEntity<>(sales, HttpStatus.OK);
     }

     @Operation(summary = "Delete flash sale", description = "Delete a flash sale (Admin only)")
     @DeleteMapping("/admin/flash-sales/{flashSaleId}")
     public ResponseEntity<Map<String, String>> deleteFlashSale(@PathVariable Long flashSaleId) {
          flashSaleService.deleteFlashSale(flashSaleId);
          return new ResponseEntity<>(Map.of("message", "Flash sale deleted"), HttpStatus.OK);
     }
}
