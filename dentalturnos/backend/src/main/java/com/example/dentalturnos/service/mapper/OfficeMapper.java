package com.example.dentalturnos.service.mapper;

import com.example.dentalturnos.domain.Office;
import com.example.dentalturnos.service.dto.OfficeDTO;
import org.mapstruct.*;

/**
 * Mapper for the entity {@link Office} and its DTO {@link OfficeDTO}.
 */
@Mapper(componentModel = "spring")
public interface OfficeMapper extends EntityMapper<OfficeDTO, Office> {}
