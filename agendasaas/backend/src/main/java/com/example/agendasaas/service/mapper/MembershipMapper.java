package com.example.agendasaas.service.mapper;

import com.example.agendasaas.domain.Company;
import com.example.agendasaas.domain.Membership;
import com.example.agendasaas.domain.User;
import com.example.agendasaas.service.dto.CompanyDTO;
import com.example.agendasaas.service.dto.MembershipDTO;
import com.example.agendasaas.service.dto.UserDTO;
import org.mapstruct.*;

/**
 * Mapper for the entity {@link Membership} and its DTO {@link MembershipDTO}.
 */
@Mapper(componentModel = "spring")
public interface MembershipMapper extends EntityMapper<MembershipDTO, Membership> {
    @Mapping(target = "company", source = "company", qualifiedByName = "companyName")
    @Mapping(target = "user", source = "user", qualifiedByName = "userLogin")
    MembershipDTO toDto(Membership s);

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
