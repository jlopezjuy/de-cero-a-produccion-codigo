package com.example.ministock.service.dto;

import com.example.ministock.domain.enumeration.PurchaseStatus;
import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * A DTO for the {@link com.example.ministock.domain.Purchase} entity.
 */
@SuppressWarnings("common-java:DuplicatedBlocks")
public class PurchaseDTO implements Serializable {

    private Long id;

    @NotNull
    private Instant orderedAt;

    private Instant receivedAt;

    @NotNull
    private PurchaseStatus status;

    @NotNull
    @DecimalMin(value = "0")
    private BigDecimal total;

    @NotNull
    private SupplierDTO supplier;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Instant getOrderedAt() {
        return orderedAt;
    }

    public void setOrderedAt(Instant orderedAt) {
        this.orderedAt = orderedAt;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }

    public void setReceivedAt(Instant receivedAt) {
        this.receivedAt = receivedAt;
    }

    public PurchaseStatus getStatus() {
        return status;
    }

    public void setStatus(PurchaseStatus status) {
        this.status = status;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public SupplierDTO getSupplier() {
        return supplier;
    }

    public void setSupplier(SupplierDTO supplier) {
        this.supplier = supplier;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof PurchaseDTO)) {
            return false;
        }

        PurchaseDTO purchaseDTO = (PurchaseDTO) o;
        if (this.id == null) {
            return false;
        }
        return Objects.equals(this.id, purchaseDTO.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "PurchaseDTO{" +
            "id=" + getId() +
            ", orderedAt='" + getOrderedAt() + "'" +
            ", receivedAt='" + getReceivedAt() + "'" +
            ", status='" + getStatus() + "'" +
            ", total=" + getTotal() +
            ", supplier=" + getSupplier() +
            "}";
    }
}
