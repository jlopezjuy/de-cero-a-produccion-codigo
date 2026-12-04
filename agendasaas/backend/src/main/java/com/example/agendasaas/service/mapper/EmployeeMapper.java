package com.example.agendasaas.service.mapper;

import com.example.agendasaas.domain.Branch;
import com.example.agendasaas.domain.Company;
import com.example.agendasaas.domain.Employee;
import com.example.agendasaas.domain.ServiceOffering;
import com.example.agendasaas.domain.User;
import com.example.agendasaas.service.dto.BranchDTO;
import com.example.agendasaas.service.dto.CompanyDTO;
import com.example.agendasaas.service.dto.EmployeeDTO;
import com.example.agendasaas.service.dto.ServiceOfferingDTO;
import com.example.agendasaas.service.dto.UserDTO;
import java.util.Set;
import java.util.stream.Collectors;
import org.mapstruct.*;

/**
 * Mapper for the entity {@link Employee} and its DTO {@link EmployeeDTO}.
 */
@Mapper(componentModel = "spring")
public interface EmployeeMapper extends EntityMapper<EmployeeDTO, Employee> {
    @Override
    @Mapping(target = "company", ignore = true)
    @Mapping(target = "companyId", ignore = true)
    @Mapping(target = "removeServices", ignore = true)
    Employee toEntity(EmployeeDTO dto);

    @Override
    @Named("partialUpdate")
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "company", ignore = true)
    @Mapping(target = "companyId", ignore = true)
    void partialUpdate(@MappingTarget Employee entity, EmployeeDTO dto);

    @Mapping(target = "company", source = "company", qualifiedByName = "companyName")
    @Mapping(target = "branch", source = "branch", qualifiedByName = "branchName")
    @Mapping(target = "user", source = "user", qualifiedByName = "userLogin")
    @Mapping(target = "serviceses", source = "serviceses", qualifiedByName = "serviceOfferingNameSet")
    EmployeeDTO toDto(Employee s);

    @Named("companyName")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "name", source = "name")
    CompanyDTO toDtoCompanyName(Company company);

    @Named("branchName")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "name", source = "name")
    BranchDTO toDtoBranchName(Branch branch);

    @Named("userLogin")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "login", source = "login")
    UserDTO toDtoUserLogin(User user);

    @Named("serviceOfferingName")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "name", source = "name")
    ServiceOfferingDTO toDtoServiceOfferingName(ServiceOffering serviceOffering);

    @Named("serviceOfferingNameSet")
    default Set<ServiceOfferingDTO> toDtoServiceOfferingNameSet(Set<ServiceOffering> serviceOffering) {
        return serviceOffering.stream().map(this::toDtoServiceOfferingName).collect(Collectors.toSet());
    }
}
