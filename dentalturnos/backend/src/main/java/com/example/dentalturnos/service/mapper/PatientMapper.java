package com.example.dentalturnos.service.mapper;

import com.example.dentalturnos.domain.Patient;
import com.example.dentalturnos.domain.User;
import com.example.dentalturnos.service.dto.PatientDTO;
import com.example.dentalturnos.service.dto.UserDTO;
import org.mapstruct.*;

/**
 * Mapper for the entity {@link Patient} and its DTO {@link PatientDTO}.
 */
@Mapper(componentModel = "spring")
public interface PatientMapper extends EntityMapper<PatientDTO, Patient> {
    @Mapping(target = "user", source = "user", qualifiedByName = "userLogin")
    PatientDTO toDto(Patient s);

    @Named("userLogin")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "login", source = "login")
    UserDTO toDtoUserLogin(User user);
}
