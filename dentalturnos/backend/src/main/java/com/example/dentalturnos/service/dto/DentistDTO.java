package com.example.dentalturnos.service.dto;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * A DTO for the {@link com.example.dentalturnos.domain.Dentist} entity.
 */
@SuppressWarnings("common-java:DuplicatedBlocks")
public class DentistDTO implements Serializable {

    private Long id;

    @NotNull
    @Size(max = 80)
    private String firstName;

    @NotNull
    @Size(max = 80)
    private String lastName;

    @NotNull
    @Size(max = 30)
    private String licenseNumber;

    @NotNull
    private Boolean active;

    private Set<SpecialtyDTO> specialtieses = new HashSet<>();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getLicenseNumber() {
        return licenseNumber;
    }

    public void setLicenseNumber(String licenseNumber) {
        this.licenseNumber = licenseNumber;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public Set<SpecialtyDTO> getSpecialtieses() {
        return specialtieses;
    }

    public void setSpecialtieses(Set<SpecialtyDTO> specialtieses) {
        this.specialtieses = specialtieses;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DentistDTO)) {
            return false;
        }

        DentistDTO dentistDTO = (DentistDTO) o;
        if (this.id == null) {
            return false;
        }
        return Objects.equals(this.id, dentistDTO.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "DentistDTO{" +
            "id=" + getId() +
            ", firstName='" + getFirstName() + "'" +
            ", lastName='" + getLastName() + "'" +
            ", licenseNumber='" + getLicenseNumber() + "'" +
            ", active='" + getActive() + "'" +
            ", specialtieses=" + getSpecialtieses() +
            "}";
    }
}
