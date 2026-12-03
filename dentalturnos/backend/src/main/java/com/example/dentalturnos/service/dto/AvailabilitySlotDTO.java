package com.example.dentalturnos.service.dto;

import com.example.dentalturnos.domain.enumeration.Weekday;
import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.time.LocalTime;
import java.util.Objects;

/**
 * A DTO for the {@link com.example.dentalturnos.domain.AvailabilitySlot} entity.
 */
@SuppressWarnings("common-java:DuplicatedBlocks")
public class AvailabilitySlotDTO implements Serializable {

    private Long id;

    @NotNull
    private Weekday dayOfWeek;

    @NotNull
    private LocalTime startTime;

    @NotNull
    private LocalTime endTime;

    @NotNull
    @Min(value = 10)
    @Max(value = 120)
    private Integer slotMinutes;

    @NotNull
    private DentistDTO dentist;

    @NotNull
    private OfficeDTO office;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Weekday getDayOfWeek() {
        return dayOfWeek;
    }

    public void setDayOfWeek(Weekday dayOfWeek) {
        this.dayOfWeek = dayOfWeek;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public Integer getSlotMinutes() {
        return slotMinutes;
    }

    public void setSlotMinutes(Integer slotMinutes) {
        this.slotMinutes = slotMinutes;
    }

    public DentistDTO getDentist() {
        return dentist;
    }

    public void setDentist(DentistDTO dentist) {
        this.dentist = dentist;
    }

    public OfficeDTO getOffice() {
        return office;
    }

    public void setOffice(OfficeDTO office) {
        this.office = office;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof AvailabilitySlotDTO)) {
            return false;
        }

        AvailabilitySlotDTO availabilitySlotDTO = (AvailabilitySlotDTO) o;
        if (this.id == null) {
            return false;
        }
        return Objects.equals(this.id, availabilitySlotDTO.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "AvailabilitySlotDTO{" +
            "id=" + getId() +
            ", dayOfWeek='" + getDayOfWeek() + "'" +
            ", startTime='" + getStartTime() + "'" +
            ", endTime='" + getEndTime() + "'" +
            ", slotMinutes=" + getSlotMinutes() +
            ", dentist=" + getDentist() +
            ", office=" + getOffice() +
            "}";
    }
}
