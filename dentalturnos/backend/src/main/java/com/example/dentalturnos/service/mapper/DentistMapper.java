package com.example.dentalturnos.service.mapper;

import com.example.dentalturnos.domain.Dentist;
import com.example.dentalturnos.domain.Specialty;
import com.example.dentalturnos.service.dto.DentistDTO;
import com.example.dentalturnos.service.dto.SpecialtyDTO;
import java.util.Set;
import java.util.stream.Collectors;
import org.mapstruct.*;

/**
 * Mapper for the entity {@link Dentist} and its DTO {@link DentistDTO}.
 */
@Mapper(componentModel = "spring")
public interface DentistMapper extends EntityMapper<DentistDTO, Dentist> {
    @Mapping(target = "specialtieses", source = "specialtieses", qualifiedByName = "specialtyNameSet")
    DentistDTO toDto(Dentist s);

    @Mapping(target = "removeSpecialties", ignore = true)
    Dentist toEntity(DentistDTO dentistDTO);

    @Named("specialtyName")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "name", source = "name")
    SpecialtyDTO toDtoSpecialtyName(Specialty specialty);

    @Named("specialtyNameSet")
    default Set<SpecialtyDTO> toDtoSpecialtyNameSet(Set<Specialty> specialty) {
        return specialty.stream().map(this::toDtoSpecialtyName).collect(Collectors.toSet());
    }
}
