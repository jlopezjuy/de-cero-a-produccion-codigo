package com.example.dentalturnos.service.mapper;

import static com.example.dentalturnos.domain.DentistAsserts.*;
import static com.example.dentalturnos.domain.DentistTestSamples.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DentistMapperTest {

    private DentistMapper dentistMapper;

    @BeforeEach
    void setUp() {
        dentistMapper = new DentistMapperImpl();
    }

    @Test
    void shouldConvertToDtoAndBack() {
        var expected = getDentistSample1();
        var actual = dentistMapper.toEntity(dentistMapper.toDto(expected));
        assertDentistAllPropertiesEquals(expected, actual);
    }
}
