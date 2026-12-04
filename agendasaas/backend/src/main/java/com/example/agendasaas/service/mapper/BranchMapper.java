package com.example.agendasaas.service.mapper;

import com.example.agendasaas.domain.Branch;
import com.example.agendasaas.domain.Company;
import com.example.agendasaas.service.dto.BranchDTO;
import com.example.agendasaas.service.dto.CompanyDTO;
import org.mapstruct.*;

/**
 * Mapper for the entity {@link Branch} and its DTO {@link BranchDTO}.
 */
@Mapper(componentModel = "spring")
public interface BranchMapper extends EntityMapper<BranchDTO, Branch> {
    @Override
    @Mapping(target = "company", ignore = true)
    @Mapping(target = "companyId", ignore = true)
    Branch toEntity(BranchDTO dto);

    @Override
    @Named("partialUpdate")
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "company", ignore = true)
    @Mapping(target = "companyId", ignore = true)
    void partialUpdate(@MappingTarget Branch entity, BranchDTO dto);

    @Mapping(target = "company", source = "company", qualifiedByName = "companyName")
    BranchDTO toDto(Branch s);

    @Named("companyName")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "name", source = "name")
    CompanyDTO toDtoCompanyName(Company company);
}
