package com.example.dentalturnos.service.mapper;

import static com.example.dentalturnos.domain.SpecialtyAsserts.*;
import static com.example.dentalturnos.domain.SpecialtyTestSamples.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SpecialtyMapperTest {

    private SpecialtyMapper specialtyMapper;

    @BeforeEach
    void setUp() {
        specialtyMapper = new SpecialtyMapperImpl();
    }

    @Test
    void shouldConvertToDtoAndBack() {
        var expected = getSpecialtySample1();
        var actual = specialtyMapper.toEntity(specialtyMapper.toDto(expected));
        assertSpecialtyAllPropertiesEquals(expected, actual);
    }
}
