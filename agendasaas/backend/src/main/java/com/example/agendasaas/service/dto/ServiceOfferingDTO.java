package com.example.agendasaas.service.dto;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * A DTO for the {@link com.example.agendasaas.domain.ServiceOffering} entity.
 */
@SuppressWarnings("common-java:DuplicatedBlocks")
public class ServiceOfferingDTO implements Serializable {

    private Long id;

    @NotNull
    @Size(max = 80)
    private String name;

    @NotNull
    @Min(value = 5)
    @Max(value = 480)
    private Integer durationMinutes;

    @DecimalMin(value = "0")
    private BigDecimal price;

    @NotNull
    private Boolean active;

    private CompanyDTO company;

    private Set<EmployeeDTO> employeeses = new HashSet<>();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(Integer durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public CompanyDTO getCompany() {
        return company;
    }

    public void setCompany(CompanyDTO company) {
        this.company = company;
    }

    public Set<EmployeeDTO> getEmployeeses() {
        return employeeses;
    }

    public void setEmployeeses(Set<EmployeeDTO> employeeses) {
        this.employeeses = employeeses;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ServiceOfferingDTO)) {
            return false;
        }

        ServiceOfferingDTO serviceOfferingDTO = (ServiceOfferingDTO) o;
        if (this.id == null) {
            return false;
        }
        return Objects.equals(this.id, serviceOfferingDTO.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "ServiceOfferingDTO{" +
            "id=" + getId() +
            ", name='" + getName() + "'" +
            ", durationMinutes=" + getDurationMinutes() +
            ", price=" + getPrice() +
            ", active='" + getActive() + "'" +
            ", company=" + getCompany() +
            ", employeeses=" + getEmployeeses() +
            "}";
    }
}
