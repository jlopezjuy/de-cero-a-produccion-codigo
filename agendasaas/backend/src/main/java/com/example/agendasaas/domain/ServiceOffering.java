package com.example.agendasaas.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.TenantId;
import org.hibernate.annotations.CacheConcurrencyStrategy;

/**
 * A ServiceOffering.
 */
@Entity
@Table(name = "service_offering")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@SuppressWarnings("common-java:DuplicatedBlocks")
public class ServiceOffering implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sequenceGenerator")
    @SequenceGenerator(name = "sequenceGenerator")
    @Column(name = "id")
    private Long id;

    @NotNull
    @Size(max = 80)
    @Column(name = "name", length = 80, nullable = false)
    private String name;

    @NotNull
    @Min(value = 5)
    @Max(value = 480)
    @Column(name = "duration_minutes", nullable = false)
    private Integer durationMinutes;

    @DecimalMin(value = "0")
    @Column(name = "price", precision = 21, scale = 2)
    private BigDecimal price;

    @NotNull
    @Column(name = "active", nullable = false)
    private Boolean active;

    /** The tenant: filled by Hibernate from the signed token, never from the request body (RF1, RF2). */
    @TenantId
    @Column(name = "company_id", nullable = false)
    private Long companyId;

    /** Read-only view of the owner company: the column is written through {@link #companyId}. */
    @ManyToOne
    @JoinColumn(name = "company_id", insertable = false, updatable = false)
    private Company company;

    @ManyToMany(fetch = FetchType.LAZY, mappedBy = "serviceses")
    @Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
    @JsonIgnoreProperties(value = { "company", "branch", "user", "serviceses" }, allowSetters = true)
    private Set<Employee> employeeses = new HashSet<>();

    // jhipster-needle-entity-add-field - JHipster will add fields here

    public Long getId() {
        return this.id;
    }

    public ServiceOffering id(Long id) {
        this.setId(id);
        return this;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return this.name;
    }

    public ServiceOffering name(String name) {
        this.setName(name);
        return this;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getDurationMinutes() {
        return this.durationMinutes;
    }

    public ServiceOffering durationMinutes(Integer durationMinutes) {
        this.setDurationMinutes(durationMinutes);
        return this;
    }

    public void setDurationMinutes(Integer durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public BigDecimal getPrice() {
        return this.price;
    }

    public ServiceOffering price(BigDecimal price) {
        this.setPrice(price);
        return this;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public Boolean getActive() {
        return this.active;
    }

    public ServiceOffering active(Boolean active) {
        this.setActive(active);
        return this;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public Company getCompany() {
        return this.company;
    }

    public Long getCompanyId() {
        return this.companyId;
    }

    public void setCompanyId(Long companyId) {
        this.companyId = companyId;
    }

    public void setCompany(Company company) {
        this.company = company;
        if (company != null && company.getId() != null) {
            this.companyId = company.getId();
        }
    }

    public ServiceOffering company(Company company) {
        this.setCompany(company);
        return this;
    }

    public Set<Employee> getEmployeeses() {
        return this.employeeses;
    }

    public void setEmployeeses(Set<Employee> employees) {
        if (this.employeeses != null) {
            this.employeeses.forEach(i -> i.removeServices(this));
        }
        if (employees != null) {
            employees.forEach(i -> i.addServices(this));
        }
        this.employeeses = employees;
    }

    public ServiceOffering employeeses(Set<Employee> employees) {
        this.setEmployeeses(employees);
        return this;
    }

    public ServiceOffering addEmployees(Employee employee) {
        this.employeeses.add(employee);
        employee.getServiceses().add(this);
        return this;
    }

    public ServiceOffering removeEmployees(Employee employee) {
        this.employeeses.remove(employee);
        employee.getServiceses().remove(this);
        return this;
    }

    // jhipster-needle-entity-add-getters-setters - JHipster will add getters and setters here

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ServiceOffering)) {
            return false;
        }
        return getId() != null && getId().equals(((ServiceOffering) o).getId());
    }

    @Override
    public int hashCode() {
        // see https://vladmihalcea.com/how-to-implement-equals-and-hashcode-using-the-jpa-entity-identifier/
        return getClass().hashCode();
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "ServiceOffering{" +
            "id=" + getId() +
            ", name='" + getName() + "'" +
            ", durationMinutes=" + getDurationMinutes() +
            ", price=" + getPrice() +
            ", active='" + getActive() + "'" +
            "}";
    }
}
