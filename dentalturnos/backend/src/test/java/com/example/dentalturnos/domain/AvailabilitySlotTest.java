package com.example.dentalturnos.domain;

import static com.example.dentalturnos.domain.AvailabilitySlotTestSamples.*;
import static com.example.dentalturnos.domain.DentistTestSamples.*;
import static com.example.dentalturnos.domain.OfficeTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.dentalturnos.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class AvailabilitySlotTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(AvailabilitySlot.class);
        AvailabilitySlot availabilitySlot1 = getAvailabilitySlotSample1();
        AvailabilitySlot availabilitySlot2 = new AvailabilitySlot();
        assertThat(availabilitySlot1).isNotEqualTo(availabilitySlot2);

        availabilitySlot2.setId(availabilitySlot1.getId());
        assertThat(availabilitySlot1).isEqualTo(availabilitySlot2);

        availabilitySlot2 = getAvailabilitySlotSample2();
        assertThat(availabilitySlot1).isNotEqualTo(availabilitySlot2);
    }

    @Test
    void dentistTest() {
        AvailabilitySlot availabilitySlot = getAvailabilitySlotRandomSampleGenerator();
        Dentist dentistBack = getDentistRandomSampleGenerator();

        availabilitySlot.setDentist(dentistBack);
        assertThat(availabilitySlot.getDentist()).isEqualTo(dentistBack);

        availabilitySlot.dentist(null);
        assertThat(availabilitySlot.getDentist()).isNull();
    }

    @Test
    void officeTest() {
        AvailabilitySlot availabilitySlot = getAvailabilitySlotRandomSampleGenerator();
        Office officeBack = getOfficeRandomSampleGenerator();

        availabilitySlot.setOffice(officeBack);
        assertThat(availabilitySlot.getOffice()).isEqualTo(officeBack);

        availabilitySlot.office(null);
        assertThat(availabilitySlot.getOffice()).isNull();
    }
}
