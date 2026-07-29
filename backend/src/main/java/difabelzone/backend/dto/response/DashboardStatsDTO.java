package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

@Schema(description = "Admin dashboard aggregated statistics")
public record DashboardStatsDTO(
    @Schema(description = "Total registered users", example = "3")
    long totalUsers,
    @Schema(description = "Total products in catalog", example = "12")
    long totalProducts,
    @Schema(description = "Total orders placed", example = "45")
    long totalOrders,
    @Schema(description = "Total revenue across all orders in IDR", example = "50000000")
    BigDecimal totalRevenue,
    @Schema(description = "Total product categories", example = "5")
    long totalCategories,
    @Schema(description = "Unread notifications count", example = "3")
    long unreadNotifications,
    @Schema(description = "Top 5 best-selling products")
    List<TopProductDTO> topProducts,
    @Schema(description = "Latest 5 orders")
    List<OrderDTO> recentOrders
) {}
