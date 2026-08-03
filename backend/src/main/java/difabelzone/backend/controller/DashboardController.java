package difabelzone.backend.controller;

import difabelzone.backend.dto.response.DashboardStatsDTO;
import difabelzone.backend.service.DashboardService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "Dashboard", description = "Admin dashboard statistics")
public class DashboardController {

     private final DashboardService dashboardService;

     public DashboardController(DashboardService dashboardService) {
          this.dashboardService = dashboardService;
     }

     @Operation(summary = "Get dashboard stats", description = "Get aggregated dashboard statistics (Admin only)")
     @GetMapping("/admin/dashboard")
     public ResponseEntity<DashboardStatsDTO> getDashboard() {
          DashboardStatsDTO stats = dashboardService.getDashboardStats();
          return new ResponseEntity<>(stats, HttpStatus.OK);
     }
}
