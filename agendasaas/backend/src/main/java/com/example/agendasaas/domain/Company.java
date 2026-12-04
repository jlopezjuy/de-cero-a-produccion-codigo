package com.example.agendasaas.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.io.Serial;
import java.io.Serializable;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

/**
 * Tenant: every business row belongs to one company.
 */
@Entity
@Table(name = "company")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@SuppressWarnings("common-java:DuplicatedBlocks")
public class Company implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sequenceGenerator")
    @SequenceGenerator(name = "sequenceGenerator")
    @Column(name = "id")
    private Long id;

    @NotNull
    @Size(max = 120)
    @Column(name = "name", length = 120, nullable = false)
    private String name;

    @NotNull
    @Pattern(regexp = "^[a-z0-9-]{3,40}$")
    @Column(name = "slug", nullable = false, unique = true)
    private String slug;

    @NotNull
    @Size(max = 40)
    @Column(name = "timezone", length = 40, nullable = false)
    private String timezone;

    @NotNull
    @Column(name = "active", nullable = false)
    private Boolean active;

    /** Brand colour as #RRGGBB, validated for contrast when saved (BrandRules). Null: the default. */
    @Column(name = "brand_color", length = 7)
    private String brandColor;

    /** Corner radius in px, 4 to 12. Null: the default. */
    @Column(name = "radius_px")
    private Integer radiusPx;

    // jhipster-needle-entity-add-field - JHipster will add fields here

    public String getBrandColor() {
        return this.brandColor;
    }

    public void setBrandColor(String brandColor) {
        this.brandColor = brandColor;
    }

    public Integer getRadiusPx() {
        return this.radiusPx;
    }

    public void setRadiusPx(Integer radiusPx) {
        this.radiusPx = radiusPx;
    }

    public Long getId() {
        return this.id;
    }

    public Company id(Long id) {
        this.setId(id);
        return this;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return this.name;
    }

    public Company name(String name) {
        this.setName(name);
        return this;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSlug() {
        return this.slug;
    }

    public Company slug(String slug) {
        this.setSlug(slug);
        return this;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getTimezone() {
        return this.timezone;
    }

    public Company timezone(String timezone) {
        this.setTimezone(timezone);
        return this;
    }

    public void setTimezone(String timezone) {
        this.timezone = timezone;
    }

    public Boolean getActive() {
        return this.active;
    }

    public Company active(Boolean active) {
        this.setActive(active);
        return this;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    // jhipster-needle-entity-add-getters-setters - JHipster will add getters and setters here

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Company)) {
            return false;
        }
        return getId() != null && getId().equals(((Company) o).getId());
    }

    @Override
    public int hashCode() {
        // see https://vladmihalcea.com/how-to-implement-equals-and-hashcode-using-the-jpa-entity-identifier/
        return getClass().hashCode();
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "Company{" +
            "id=" + getId() +
            ", name='" + getName() + "'" +
            ", slug='" + getSlug() + "'" +
            ", timezone='" + getTimezone() + "'" +
            ", active='" + getActive() + "'" +
            "}";
    }
}
