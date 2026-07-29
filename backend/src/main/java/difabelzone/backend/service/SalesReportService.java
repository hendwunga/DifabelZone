package difabelzone.backend.service;

import difabelzone.backend.dto.response.SalesReportDTO;

public interface SalesReportService {
     SalesReportDTO getDailyReport(String date);
     SalesReportDTO getMonthlyReport(int year, int month);
     SalesReportDTO getYearlyReport(int year);
}
