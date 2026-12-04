package com.example.ministock.service.mapper;

import com.example.ministock.domain.Customer;
import com.example.ministock.domain.Sale;
import com.example.ministock.domain.User;
import com.example.ministock.service.dto.CustomerDTO;
import com.example.ministock.service.dto.SaleDTO;
import com.example.ministock.service.dto.UserDTO;
import org.mapstruct.*;

/**
 * Mapper for the entity {@link Sale} and its DTO {@link SaleDTO}.
 */
@Mapper(componentModel = "spring")
public interface SaleMapper extends EntityMapper<SaleDTO, Sale> {
    @Mapping(target = "customer", source = "customer", qualifiedByName = "customerName")
    @Mapping(target = "seller", source = "seller", qualifiedByName = "userLogin")
    SaleDTO toDto(Sale s);

    @Named("customerName")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "name", source = "name")
    CustomerDTO toDtoCustomerName(Customer customer);

    @Named("userLogin")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "login", source = "login")
    UserDTO toDtoUserLogin(User user);
}
