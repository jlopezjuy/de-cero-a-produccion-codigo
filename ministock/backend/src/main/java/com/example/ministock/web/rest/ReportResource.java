package com.example.ministock.web.rest;

import com.example.ministock.service.ReportService;
import com.example.ministock.service.dto.ProductDTO;
import com.example.ministock.service.dto.SalesReport;
import java.time.Instant;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Reports for administrators (SecurityConfiguration).
 */
@RestController
@RequestMapping("/api/reports")
public class ReportResource {

    private final ReportService reportService;

    public ReportResource(ReportService reportService) {
        this.reportService = reportService;
    }

    /** GET /api/reports/low-stock : active products below their minimum stock. */
    @GetMapping("/low-stock")
    public List<ProductDTO> lowStock() {
        return reportService.lowStock();
    }

    /** GET /api/reports/sales?from=&amp;to= : completed sales in [from, to), by payment method and by seller. */
    @GetMapping("/sales")
    public SalesReport sales(@RequestParam("from") Instant from, @RequestParam("to") Instant to) {
        return reportService.sales(from, to);
    }
}
