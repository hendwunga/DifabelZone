package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Schema(description = "Sales report data")
public record SalesReportDTO(
    @Schema(description = "Report period", example = "WEEKLY")
    String period,
    @Schema(description = "Total orders in period", example = "12")
    int totalOrders,
    @Schema(description = "Total revenue in IDR", example = "15000000")
    BigDecimal totalRevenue,
    @Schema(description = "Total products sold", example = "25")
    int totalProductsSold,
    @Schema(description = "Daily breakdown of sales")
    List<Map<String, Object>> dailyBreakdown
) {}
