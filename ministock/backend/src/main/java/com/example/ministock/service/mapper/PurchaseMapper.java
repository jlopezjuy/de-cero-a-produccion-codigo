package com.example.ministock.service.mapper;

import com.example.ministock.domain.Purchase;
import com.example.ministock.domain.Supplier;
import com.example.ministock.service.dto.PurchaseDTO;
import com.example.ministock.service.dto.SupplierDTO;
import org.mapstruct.*;

/**
 * Mapper for the entity {@link Purchase} and its DTO {@link PurchaseDTO}.
 */
@Mapper(componentModel = "spring")
public interface PurchaseMapper extends EntityMapper<PurchaseDTO, Purchase> {
    @Mapping(target = "supplier", source = "supplier", qualifiedByName = "supplierName")
    PurchaseDTO toDto(Purchase s);

    @Named("supplierName")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "name", source = "name")
    SupplierDTO toDtoSupplierName(Supplier supplier);
}
