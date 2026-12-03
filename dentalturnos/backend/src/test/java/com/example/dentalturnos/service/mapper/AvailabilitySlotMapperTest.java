package com.example.dentalturnos.service.mapper;

import static com.example.dentalturnos.domain.AvailabilitySlotAsserts.*;
import static com.example.dentalturnos.domain.AvailabilitySlotTestSamples.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AvailabilitySlotMapperTest {

    private AvailabilitySlotMapper availabilitySlotMapper;

    @BeforeEach
    void setUp() {
        availabilitySlotMapper = new AvailabilitySlotMapperImpl();
    }

    @Test
    void shouldConvertToDtoAndBack() {
        var expected = getAvailabilitySlotSample1();
        var actual = availabilitySlotMapper.toEntity(availabilitySlotMapper.toDto(expected));
        assertAvailabilitySlotAllPropertiesEquals(expected, actual);
    }
}
