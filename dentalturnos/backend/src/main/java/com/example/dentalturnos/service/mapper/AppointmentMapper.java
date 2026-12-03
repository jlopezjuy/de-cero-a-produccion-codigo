package com.example.dentalturnos.service.mapper;

import com.example.dentalturnos.domain.Appointment;
import com.example.dentalturnos.domain.Dentist;
import com.example.dentalturnos.domain.Office;
import com.example.dentalturnos.domain.Patient;
import com.example.dentalturnos.service.dto.AppointmentDTO;
import com.example.dentalturnos.service.dto.DentistDTO;
import com.example.dentalturnos.service.dto.OfficeDTO;
import com.example.dentalturnos.service.dto.PatientDTO;
import org.mapstruct.*;

/**
 * Mapper for the entity {@link Appointment} and its DTO {@link AppointmentDTO}.
 */
@Mapper(componentModel = "spring")
public interface AppointmentMapper extends EntityMapper<AppointmentDTO, Appointment> {
    @Mapping(target = "patient", source = "patient", qualifiedByName = "patientDocumentNumber")
    @Mapping(target = "dentist", source = "dentist", qualifiedByName = "dentistLastName")
    @Mapping(target = "office", source = "office", qualifiedByName = "officeName")
    AppointmentDTO toDto(Appointment s);

    @Named("patientDocumentNumber")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "documentNumber", source = "documentNumber")
    @Mapping(target = "firstName", source = "firstName")
    @Mapping(target = "lastName", source = "lastName")
    PatientDTO toDtoPatientDocumentNumber(Patient patient);

    @Named("dentistLastName")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "firstName", source = "firstName")
    @Mapping(target = "lastName", source = "lastName")
    DentistDTO toDtoDentistLastName(Dentist dentist);

    @Named("officeName")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "name", source = "name")
    OfficeDTO toDtoOfficeName(Office office);
}
