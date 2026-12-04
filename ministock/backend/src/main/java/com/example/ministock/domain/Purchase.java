package com.example.ministock.domain;

import com.example.ministock.domain.enumeration.PurchaseStatus;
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
 * A Purchase.
 */
@Entity
@Table(name = "purchase")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@SuppressWarnings("common-java:DuplicatedBlocks")
public class Purchase implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sequenceGenerator")
    @SequenceGenerator(name = "sequenceGenerator")
    @Column(name = "id")
    private Long id;

    @NotNull
    @Column(name = "ordered_at", nullable = false)
    private Instant orderedAt;

    @Column(name = "received_at")
    private Instant receivedAt;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private PurchaseStatus status;

    @NotNull
    @DecimalMin(value = "0")
    @Column(name = "total", precision = 21, scale = 2, nullable = false)
    private BigDecimal total;

    @ManyToOne(optional = false)
    @NotNull
    private Supplier supplier;

    @OneToMany(fetch = FetchType.LAZY, mappedBy = "purchase")
    @Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
    @JsonIgnoreProperties(value = { "purchase", "product" }, allowSetters = true)
    private Set<PurchaseItem> itemses = new HashSet<>();

    // jhipster-needle-entity-add-field - JHipster will add fields here

    public Long getId() {
        return this.id;
    }

    public Purchase id(Long id) {
        this.setId(id);
        return this;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Instant getOrderedAt() {
        return this.orderedAt;
    }

    public Purchase orderedAt(Instant orderedAt) {
        this.setOrderedAt(orderedAt);
        return this;
    }

    public void setOrderedAt(Instant orderedAt) {
        this.orderedAt = orderedAt;
    }

    public Instant getReceivedAt() {
        return this.receivedAt;
    }

    public Purchase receivedAt(Instant receivedAt) {
        this.setReceivedAt(receivedAt);
        return this;
    }

    public void setReceivedAt(Instant receivedAt) {
        this.receivedAt = receivedAt;
    }

    public PurchaseStatus getStatus() {
        return this.status;
    }

    public Purchase status(PurchaseStatus status) {
        this.setStatus(status);
        return this;
    }

    public void setStatus(PurchaseStatus status) {
        this.status = status;
    }

    public BigDecimal getTotal() {
        return this.total;
    }

    public Purchase total(BigDecimal total) {
        this.setTotal(total);
        return this;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public Supplier getSupplier() {
        return this.supplier;
    }

    public void setSupplier(Supplier supplier) {
        this.supplier = supplier;
    }

    public Purchase supplier(Supplier supplier) {
        this.setSupplier(supplier);
        return this;
    }

    public Set<PurchaseItem> getItemses() {
        return this.itemses;
    }

    public void setItemses(Set<PurchaseItem> purchaseItems) {
        if (this.itemses != null) {
            this.itemses.forEach(i -> i.setPurchase(null));
        }
        if (purchaseItems != null) {
            purchaseItems.forEach(i -> i.setPurchase(this));
        }
        this.itemses = purchaseItems;
    }

    public Purchase itemses(Set<PurchaseItem> purchaseItems) {
        this.setItemses(purchaseItems);
        return this;
    }

    public Purchase addItems(PurchaseItem purchaseItem) {
        this.itemses.add(purchaseItem);
        purchaseItem.setPurchase(this);
        return this;
    }

    public Purchase removeItems(PurchaseItem purchaseItem) {
        this.itemses.remove(purchaseItem);
        purchaseItem.setPurchase(null);
        return this;
    }

    // jhipster-needle-entity-add-getters-setters - JHipster will add getters and setters here

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Purchase)) {
            return false;
        }
        return getId() != null && getId().equals(((Purchase) o).getId());
    }

    @Override
    public int hashCode() {
        // see https://vladmihalcea.com/how-to-implement-equals-and-hashcode-using-the-jpa-entity-identifier/
        return getClass().hashCode();
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "Purchase{" +
            "id=" + getId() +
            ", orderedAt='" + getOrderedAt() + "'" +
            ", receivedAt='" + getReceivedAt() + "'" +
            ", status='" + getStatus() + "'" +
            ", total=" + getTotal() +
            "}";
    }
}
