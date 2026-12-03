package com.example.dentalturnos.service.mapper;

import com.example.dentalturnos.domain.Dentist;
import com.example.dentalturnos.domain.Specialty;
import com.example.dentalturnos.service.dto.DentistDTO;
import com.example.dentalturnos.service.dto.SpecialtyDTO;
import java.util.Set;
import java.util.stream.Collectors;
import org.mapstruct.*;

/**
 * Mapper for the entity {@link Specialty} and its DTO {@link SpecialtyDTO}.
 */
@Mapper(componentModel = "spring")
public interface SpecialtyMapper extends EntityMapper<SpecialtyDTO, Specialty> {
    @Mapping(target = "dentistses", source = "dentistses", qualifiedByName = "dentistIdSet")
    SpecialtyDTO toDto(Specialty s);

    @Mapping(target = "dentistses", ignore = true)
    @Mapping(target = "removeDentists", ignore = true)
    Specialty toEntity(SpecialtyDTO specialtyDTO);

    @Named("dentistId")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    DentistDTO toDtoDentistId(Dentist dentist);

    @Named("dentistIdSet")
    default Set<DentistDTO> toDtoDentistIdSet(Set<Dentist> dentist) {
        return dentist.stream().map(this::toDtoDentistId).collect(Collectors.toSet());
    }
}
