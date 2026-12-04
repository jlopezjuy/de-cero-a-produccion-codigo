package com.example.agendasaas.service.mapper;

import com.example.agendasaas.domain.Company;
import com.example.agendasaas.domain.Employee;
import com.example.agendasaas.domain.WorkingHours;
import com.example.agendasaas.service.dto.CompanyDTO;
import com.example.agendasaas.service.dto.EmployeeDTO;
import com.example.agendasaas.service.dto.WorkingHoursDTO;
import org.mapstruct.*;

/**
 * Mapper for the entity {@link WorkingHours} and its DTO {@link WorkingHoursDTO}.
 */
@Mapper(componentModel = "spring")
public interface WorkingHoursMapper extends EntityMapper<WorkingHoursDTO, WorkingHours> {
    @Override
    @Mapping(target = "company", ignore = true)
    @Mapping(target = "companyId", ignore = true)
    WorkingHours toEntity(WorkingHoursDTO dto);

    @Override
    @Named("partialUpdate")
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "company", ignore = true)
    @Mapping(target = "companyId", ignore = true)
    void partialUpdate(@MappingTarget WorkingHours entity, WorkingHoursDTO dto);

    @Mapping(target = "company", source = "company", qualifiedByName = "companyName")
    @Mapping(target = "employee", source = "employee", qualifiedByName = "employeeDisplayName")
    WorkingHoursDTO toDto(WorkingHours s);

    @Named("companyName")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "name", source = "name")
    CompanyDTO toDtoCompanyName(Company company);

    @Named("employeeDisplayName")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "displayName", source = "displayName")
    EmployeeDTO toDtoEmployeeDisplayName(Employee employee);
}
