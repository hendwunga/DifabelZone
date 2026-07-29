package difabelzone.backend.service.impl;

import difabelzone.backend.entity.Order;
import difabelzone.backend.dto.response.SalesReportDTO;
import difabelzone.backend.repository.OrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import difabelzone.backend.service.SalesReportService;

@Service
public class SalesReportServiceImpl implements SalesReportService {

     private final OrderRepository orderRepository;

     public SalesReportServiceImpl(OrderRepository orderRepository) {
          this.orderRepository = orderRepository;
     }

     @Override
     public SalesReportDTO getDailyReport(String date) {
          LocalDate reportDate = LocalDate.parse(date);
          return buildReport(reportDate, reportDate);
     }

     @Override
     public SalesReportDTO getMonthlyReport(int year, int month) {
          YearMonth ym = YearMonth.of(year, month);
          LocalDate start = ym.atDay(1);
          LocalDate end = ym.atEndOfMonth();
          return buildReport(start, end);
     }

     @Override
     public SalesReportDTO getYearlyReport(int year) {
          LocalDate start = LocalDate.of(year, 1, 1);
          LocalDate end = LocalDate.of(year, 12, 31);
          return buildReport(start, end);
     }

     private SalesReportDTO buildReport(LocalDate start, LocalDate end) {
          List<Order> orders = orderRepository.findByOrderDateBetweenOrderByOrderDateAsc(start, end);

          int totalOrders = orders.size();
          BigDecimal totalRevenue = orders.stream()
                  .map(o -> o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO)
                  .reduce(BigDecimal.ZERO, BigDecimal::add);

          int totalProductsSold = orders.stream()
                  .flatMap(o -> o.getOrderItems().stream())
                  .mapToInt(item -> item.getQuantity() != null ? item.getQuantity() : 0)
                  .sum();

          Map<LocalDate, BigDecimal[]> dailyMap = new LinkedHashMap<>();
          LocalDate current = start;
          while (!current.isAfter(end)) {
               dailyMap.put(current, new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
               current = current.plusDays(1);
          }

          for (Order order : orders) {
               BigDecimal[] arr = dailyMap.getOrDefault(order.getOrderDate(), new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
               arr[0] = arr[0].add(BigDecimal.ONE);
               arr[1] = arr[1].add(order.getTotalAmount() != null ? order.getTotalAmount() : BigDecimal.ZERO);
               dailyMap.put(order.getOrderDate(), arr);
          }

          List<Map<String, Object>> dailyBreakdown = dailyMap.entrySet().stream()
                  .map(e -> {
                       Map<String, Object> m = new LinkedHashMap<>();
                       m.put("date", e.getKey().toString());
                       m.put("orders", e.getValue()[0].intValue());
                       m.put("revenue", e.getValue()[1]);
                       return m;
                  })
                  .toList();

          String period = start.equals(end) ? start.toString() : start + " to " + end;

          return new SalesReportDTO(period, totalOrders, totalRevenue, totalProductsSold, dailyBreakdown);
     }
}
