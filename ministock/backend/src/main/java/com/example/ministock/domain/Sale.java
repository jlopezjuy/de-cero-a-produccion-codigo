package com.example.ministock.domain;

import com.example.ministock.domain.enumeration.PaymentMethod;
import com.example.ministock.domain.enumeration.SaleStatus;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

/**
 * A Sale.
 */
@Entity
@Table(name = "sale")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@SuppressWarnings("common-java:DuplicatedBlocks")
public class Sale implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sequenceGenerator")
    @SequenceGenerator(name = "sequenceGenerator")
    @Column(name = "id")
    private Long id;

    @NotNull
    @Column(name = "sold_at", nullable = false)
    private Instant soldAt;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private SaleStatus status;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false)
    private PaymentMethod paymentMethod;

    @NotNull
    @DecimalMin(value = "0")
    @Column(name = "total", precision = 21, scale = 2, nullable = false)
    private BigDecimal total;

    @ManyToOne(fetch = FetchType.LAZY)
    private Customer customer;

    @ManyToOne(optional = false)
    @NotNull
    private User seller;

    @OneToMany(fetch = FetchType.LAZY, mappedBy = "sale")
    @Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
    @JsonIgnoreProperties(value = { "sale", "product" }, allowSetters = true)
    private Set<SaleItem> itemses = new HashSet<>();

    // jhipster-needle-entity-add-field - JHipster will add fields here

    public Long getId() {
        return this.id;
    }

    public Sale id(Long id) {
        this.setId(id);
        return this;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Instant getSoldAt() {
        return this.soldAt;
    }

    public Sale soldAt(Instant soldAt) {
        this.setSoldAt(soldAt);
        return this;
    }

    public void setSoldAt(Instant soldAt) {
        this.soldAt = soldAt;
    }

    public SaleStatus getStatus() {
        return this.status;
    }

    public Sale status(SaleStatus status) {
        this.setStatus(status);
        return this;
    }

    public void setStatus(SaleStatus status) {
        this.status = status;
    }

    public PaymentMethod getPaymentMethod() {
        return this.paymentMethod;
    }

    public Sale paymentMethod(PaymentMethod paymentMethod) {
        this.setPaymentMethod(paymentMethod);
        return this;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public BigDecimal getTotal() {
        return this.total;
    }

    public Sale total(BigDecimal total) {
        this.setTotal(total);
        return this;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public Customer getCustomer() {
        return this.customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public Sale customer(Customer customer) {
        this.setCustomer(customer);
        return this;
    }

    public User getSeller() {
        return this.seller;
    }

    public void setSeller(User user) {
        this.seller = user;
    }

    public Sale seller(User user) {
        this.setSeller(user);
        return this;
    }

    public Set<SaleItem> getItemses() {
        return this.itemses;
    }

    public void setItemses(Set<SaleItem> saleItems) {
        if (this.itemses != null) {
            this.itemses.forEach(i -> i.setSale(null));
        }
        if (saleItems != null) {
            saleItems.forEach(i -> i.setSale(this));
        }
        this.itemses = saleItems;
    }

    public Sale itemses(Set<SaleItem> saleItems) {
        this.setItemses(saleItems);
        return this;
    }

    public Sale addItems(SaleItem saleItem) {
        this.itemses.add(saleItem);
        saleItem.setSale(this);
        return this;
    }

    public Sale removeItems(SaleItem saleItem) {
        this.itemses.remove(saleItem);
        saleItem.setSale(null);
        return this;
    }

    // jhipster-needle-entity-add-getters-setters - JHipster will add getters and setters here

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Sale)) {
            return false;
        }
        return getId() != null && getId().equals(((Sale) o).getId());
    }

    @Override
    public int hashCode() {
        // see https://vladmihalcea.com/how-to-implement-equals-and-hashcode-using-the-jpa-entity-identifier/
        return getClass().hashCode();
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "Sale{" +
            "id=" + getId() +
            ", soldAt='" + getSoldAt() + "'" +
            ", status='" + getStatus() + "'" +
            ", paymentMethod='" + getPaymentMethod() + "'" +
            ", total=" + getTotal() +
            "}";
    }
}
