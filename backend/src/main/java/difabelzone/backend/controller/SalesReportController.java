package difabelzone.backend.controller;

import difabelzone.backend.dto.response.SalesReportDTO;
import difabelzone.backend.service.SalesReportService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "Sales Report", description = "Sales reporting and analytics (Admin only)")
public class SalesReportController {

     private final SalesReportService salesReportService;

     public SalesReportController(SalesReportService salesReportService) {
          this.salesReportService = salesReportService;
     }

     @Operation(summary = "Get daily sales report")
     @GetMapping("/admin/reports/daily")
     public ResponseEntity<SalesReportDTO> getDailyReport(@RequestParam String date) {
          SalesReportDTO report = salesReportService.getDailyReport(date);
          return new ResponseEntity<>(report, HttpStatus.OK);
     }

     @Operation(summary = "Get monthly sales report")
     @GetMapping("/admin/reports/monthly")
     public ResponseEntity<SalesReportDTO> getMonthlyReport(@RequestParam int year, @RequestParam int month) {
          SalesReportDTO report = salesReportService.getMonthlyReport(year, month);
          return new ResponseEntity<>(report, HttpStatus.OK);
     }

     @Operation(summary = "Get yearly sales report")
     @GetMapping("/admin/reports/yearly")
     public ResponseEntity<SalesReportDTO> getYearlyReport(@RequestParam int year) {
          SalesReportDTO report = salesReportService.getYearlyReport(year);
          return new ResponseEntity<>(report, HttpStatus.OK);
     }
}
