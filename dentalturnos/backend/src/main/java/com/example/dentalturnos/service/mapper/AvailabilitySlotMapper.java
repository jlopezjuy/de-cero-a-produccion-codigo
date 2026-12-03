package com.example.dentalturnos.service.mapper;

import com.example.dentalturnos.domain.AvailabilitySlot;
import com.example.dentalturnos.domain.Dentist;
import com.example.dentalturnos.domain.Office;
import com.example.dentalturnos.service.dto.AvailabilitySlotDTO;
import com.example.dentalturnos.service.dto.DentistDTO;
import com.example.dentalturnos.service.dto.OfficeDTO;
import org.mapstruct.*;

/**
 * Mapper for the entity {@link AvailabilitySlot} and its DTO {@link AvailabilitySlotDTO}.
 */
@Mapper(componentModel = "spring")
public interface AvailabilitySlotMapper extends EntityMapper<AvailabilitySlotDTO, AvailabilitySlot> {
    @Mapping(target = "dentist", source = "dentist", qualifiedByName = "dentistLastName")
    @Mapping(target = "office", source = "office", qualifiedByName = "officeName")
    AvailabilitySlotDTO toDto(AvailabilitySlot s);

    @Named("dentistLastName")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "lastName", source = "lastName")
    DentistDTO toDtoDentistLastName(Dentist dentist);

    @Named("officeName")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "name", source = "name")
    OfficeDTO toDtoOfficeName(Office office);
}
