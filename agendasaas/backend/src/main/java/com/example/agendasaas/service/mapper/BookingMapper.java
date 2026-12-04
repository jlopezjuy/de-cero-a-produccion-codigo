package com.example.agendasaas.service.mapper;

import com.example.agendasaas.domain.Booking;
import com.example.agendasaas.domain.Branch;
import com.example.agendasaas.domain.Company;
import com.example.agendasaas.domain.Customer;
import com.example.agendasaas.domain.Employee;
import com.example.agendasaas.domain.ServiceOffering;
import com.example.agendasaas.service.dto.BookingDTO;
import com.example.agendasaas.service.dto.BranchDTO;
import com.example.agendasaas.service.dto.CompanyDTO;
import com.example.agendasaas.service.dto.CustomerDTO;
import com.example.agendasaas.service.dto.EmployeeDTO;
import com.example.agendasaas.service.dto.ServiceOfferingDTO;
import org.mapstruct.*;

/**
 * Mapper for the entity {@link Booking} and its DTO {@link BookingDTO}.
 */
@Mapper(componentModel = "spring")
public interface BookingMapper extends EntityMapper<BookingDTO, Booking> {
    @Override
    @Mapping(target = "company", ignore = true)
    @Mapping(target = "companyId", ignore = true)
    Booking toEntity(BookingDTO dto);

    @Override
    @Named("partialUpdate")
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "company", ignore = true)
    @Mapping(target = "companyId", ignore = true)
    void partialUpdate(@MappingTarget Booking entity, BookingDTO dto);

    @Mapping(target = "company", source = "company", qualifiedByName = "companyName")
    @Mapping(target = "branch", source = "branch", qualifiedByName = "branchName")
    @Mapping(target = "employee", source = "employee", qualifiedByName = "employeeDisplayName")
    @Mapping(target = "service", source = "service", qualifiedByName = "serviceOfferingName")
    @Mapping(target = "customer", source = "customer", qualifiedByName = "customerFullName")
    BookingDTO toDto(Booking s);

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

    @Named("employeeDisplayName")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "displayName", source = "displayName")
    EmployeeDTO toDtoEmployeeDisplayName(Employee employee);

    @Named("serviceOfferingName")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "name", source = "name")
    ServiceOfferingDTO toDtoServiceOfferingName(ServiceOffering serviceOffering);

    @Named("customerFullName")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "fullName", source = "fullName")
    CustomerDTO toDtoCustomerFullName(Customer customer);
}
