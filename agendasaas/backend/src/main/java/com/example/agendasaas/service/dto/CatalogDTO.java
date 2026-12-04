package com.example.agendasaas.service.dto;

import java.math.BigDecimal;
import java.util.List;

/** Everything the booking screens need in one call. Any professional of the company can do any service. */
public record CatalogDTO(PublicCompanyDTO company, List<Branch> branches, List<Professional> professionals, List<Service> services) {
    public record Branch(Long id, String name, String address) {}

    public record Professional(Long id, String name, Long branchId) {}

    public record Service(Long id, String name, Integer durationMinutes, BigDecimal price) {}
}
