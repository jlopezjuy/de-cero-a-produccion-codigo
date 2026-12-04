package com.example.agendasaas.service.mapper;

import com.example.agendasaas.domain.Company;
import com.example.agendasaas.domain.Employee;
import com.example.agendasaas.domain.ServiceOffering;
import com.example.agendasaas.service.dto.CompanyDTO;
import com.example.agendasaas.service.dto.EmployeeDTO;
import com.example.agendasaas.service.dto.ServiceOfferingDTO;
import java.util.Set;
import java.util.stream.Collectors;
import org.mapstruct.*;

/**
 * Mapper for the entity {@link ServiceOffering} and its DTO {@link ServiceOfferingDTO}.
 */
@Mapper(componentModel = "spring")
public interface ServiceOfferingMapper extends EntityMapper<ServiceOfferingDTO, ServiceOffering> {
    @Override
    @Mapping(target = "company", ignore = true)
    @Mapping(target = "companyId", ignore = true)
    @Mapping(target = "employeeses", ignore = true)
    @Mapping(target = "removeEmployees", ignore = true)
    ServiceOffering toEntity(ServiceOfferingDTO dto);

    @Override
    @Named("partialUpdate")
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "company", ignore = true)
    @Mapping(target = "companyId", ignore = true)
    void partialUpdate(@MappingTarget ServiceOffering entity, ServiceOfferingDTO dto);

    @Mapping(target = "company", source = "company", qualifiedByName = "companyName")
    @Mapping(target = "employeeses", source = "employeeses", qualifiedByName = "employeeIdSet")
    ServiceOfferingDTO toDto(ServiceOffering s);

    @Named("companyName")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "name", source = "name")
    CompanyDTO toDtoCompanyName(Company company);

    @Named("employeeId")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    EmployeeDTO toDtoEmployeeId(Employee employee);

    @Named("employeeIdSet")
    default Set<EmployeeDTO> toDtoEmployeeIdSet(Set<Employee> employee) {
        return employee.stream().map(this::toDtoEmployeeId).collect(Collectors.toSet());
    }
}
