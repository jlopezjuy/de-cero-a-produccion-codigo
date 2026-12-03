package com.example.dentalturnos.service.mapper;

import static com.example.dentalturnos.domain.OfficeAsserts.*;
import static com.example.dentalturnos.domain.OfficeTestSamples.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OfficeMapperTest {

    private OfficeMapper officeMapper;

    @BeforeEach
    void setUp() {
        officeMapper = new OfficeMapperImpl();
    }

    @Test
    void shouldConvertToDtoAndBack() {
        var expected = getOfficeSample1();
        var actual = officeMapper.toEntity(officeMapper.toDto(expected));
        assertOfficeAllPropertiesEquals(expected, actual);
    }
}
