package com.example.ministock.service.mapper;

import com.example.ministock.domain.Product;
import com.example.ministock.domain.Sale;
import com.example.ministock.domain.SaleItem;
import com.example.ministock.service.dto.ProductDTO;
import com.example.ministock.service.dto.SaleDTO;
import com.example.ministock.service.dto.SaleItemDTO;
import org.mapstruct.*;

/**
 * Mapper for the entity {@link SaleItem} and its DTO {@link SaleItemDTO}.
 */
@Mapper(componentModel = "spring")
public interface SaleItemMapper extends EntityMapper<SaleItemDTO, SaleItem> {
    @Mapping(target = "sale", source = "sale", qualifiedByName = "saleId")
    @Mapping(target = "product", source = "product", qualifiedByName = "productName")
    SaleItemDTO toDto(SaleItem s);

    @Named("saleId")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    SaleDTO toDtoSaleId(Sale sale);

    @Named("productName")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "name", source = "name")
    ProductDTO toDtoProductName(Product product);
}
