package com.example.ministock.service.mapper;

import com.example.ministock.domain.Product;
import com.example.ministock.domain.Purchase;
import com.example.ministock.domain.PurchaseItem;
import com.example.ministock.service.dto.ProductDTO;
import com.example.ministock.service.dto.PurchaseDTO;
import com.example.ministock.service.dto.PurchaseItemDTO;
import org.mapstruct.*;

/**
 * Mapper for the entity {@link PurchaseItem} and its DTO {@link PurchaseItemDTO}.
 */
@Mapper(componentModel = "spring")
public interface PurchaseItemMapper extends EntityMapper<PurchaseItemDTO, PurchaseItem> {
    @Mapping(target = "purchase", source = "purchase", qualifiedByName = "purchaseId")
    @Mapping(target = "product", source = "product", qualifiedByName = "productName")
    PurchaseItemDTO toDto(PurchaseItem s);

    @Named("purchaseId")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    PurchaseDTO toDtoPurchaseId(Purchase purchase);

    @Named("productName")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "name", source = "name")
    ProductDTO toDtoProductName(Product product);
}
