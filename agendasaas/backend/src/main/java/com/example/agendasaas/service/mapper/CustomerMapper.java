package com.example.agendasaas.service.mapper;

import com.example.agendasaas.domain.Company;
import com.example.agendasaas.domain.Customer;
import com.example.agendasaas.domain.User;
import com.example.agendasaas.service.dto.CompanyDTO;
import com.example.agendasaas.service.dto.CustomerDTO;
import com.example.agendasaas.service.dto.UserDTO;
import org.mapstruct.*;

/**
 * Mapper for the entity {@link Customer} and its DTO {@link CustomerDTO}.
 */
@Mapper(componentModel = "spring")
public interface CustomerMapper extends EntityMapper<CustomerDTO, Customer> {
    @Override
    @Mapping(target = "company", ignore = true)
    @Mapping(target = "companyId", ignore = true)
    Customer toEntity(CustomerDTO dto);

    @Override
    @Named("partialUpdate")
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "company", ignore = true)
    @Mapping(target = "companyId", ignore = true)
    void partialUpdate(@MappingTarget Customer entity, CustomerDTO dto);

    @Mapping(target = "company", source = "company", qualifiedByName = "companyName")
    @Mapping(target = "user", source = "user", qualifiedByName = "userLogin")
    CustomerDTO toDto(Customer s);

    @Named("companyName")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "name", source = "name")
    CompanyDTO toDtoCompanyName(Company company);

    @Named("userLogin")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "login", source = "login")
    UserDTO toDtoUserLogin(User user);
}
