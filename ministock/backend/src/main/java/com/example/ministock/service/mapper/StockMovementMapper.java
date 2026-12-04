package com.example.ministock.service.mapper;

import com.example.ministock.domain.Product;
import com.example.ministock.domain.StockMovement;
import com.example.ministock.domain.User;
import com.example.ministock.service.dto.ProductDTO;
import com.example.ministock.service.dto.StockMovementDTO;
import com.example.ministock.service.dto.UserDTO;
import org.mapstruct.*;

/**
 * Mapper for the entity {@link StockMovement} and its DTO {@link StockMovementDTO}.
 */
@Mapper(componentModel = "spring")
public interface StockMovementMapper extends EntityMapper<StockMovementDTO, StockMovement> {
    @Mapping(target = "product", source = "product", qualifiedByName = "productName")
    @Mapping(target = "createdBy", source = "createdBy", qualifiedByName = "userLogin")
    StockMovementDTO toDto(StockMovement s);

    @Named("productName")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "name", source = "name")
    ProductDTO toDtoProductName(Product product);

    @Named("userLogin")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "login", source = "login")
    UserDTO toDtoUserLogin(User user);
}
