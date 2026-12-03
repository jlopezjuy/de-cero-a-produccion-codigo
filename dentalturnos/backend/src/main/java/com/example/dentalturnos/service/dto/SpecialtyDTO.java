package com.example.dentalturnos.service.dto;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * A DTO for the {@link com.example.dentalturnos.domain.Specialty} entity.
 */
@SuppressWarnings("common-java:DuplicatedBlocks")
public class SpecialtyDTO implements Serializable {

    private Long id;

    @NotNull
    @Size(max = 60)
    private String name;

    private Set<DentistDTO> dentistses = new HashSet<>();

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

    public Set<DentistDTO> getDentistses() {
        return dentistses;
    }

    public void setDentistses(Set<DentistDTO> dentistses) {
        this.dentistses = dentistses;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof SpecialtyDTO)) {
            return false;
        }

        SpecialtyDTO specialtyDTO = (SpecialtyDTO) o;
        if (this.id == null) {
            return false;
        }
        return Objects.equals(this.id, specialtyDTO.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "SpecialtyDTO{" +
            "id=" + getId() +
            ", name='" + getName() + "'" +
            ", dentistses=" + getDentistses() +
            "}";
    }
}
