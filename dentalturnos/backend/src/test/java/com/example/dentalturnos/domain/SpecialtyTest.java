package com.example.dentalturnos.domain;

import static com.example.dentalturnos.domain.DentistTestSamples.*;
import static com.example.dentalturnos.domain.SpecialtyTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.dentalturnos.web.rest.TestUtil;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SpecialtyTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(Specialty.class);
        Specialty specialty1 = getSpecialtySample1();
        Specialty specialty2 = new Specialty();
        assertThat(specialty1).isNotEqualTo(specialty2);

        specialty2.setId(specialty1.getId());
        assertThat(specialty1).isEqualTo(specialty2);

        specialty2 = getSpecialtySample2();
        assertThat(specialty1).isNotEqualTo(specialty2);
    }

    @Test
    void dentistsTest() {
        Specialty specialty = getSpecialtyRandomSampleGenerator();
        Dentist dentistBack = getDentistRandomSampleGenerator();

        specialty.addDentists(dentistBack);
        assertThat(specialty.getDentistses()).containsOnly(dentistBack);
        assertThat(dentistBack.getSpecialtieses()).containsOnly(specialty);

        specialty.removeDentists(dentistBack);
        assertThat(specialty.getDentistses()).doesNotContain(dentistBack);
        assertThat(dentistBack.getSpecialtieses()).doesNotContain(specialty);

        specialty.dentistses(new HashSet<>(Set.of(dentistBack)));
        assertThat(specialty.getDentistses()).containsOnly(dentistBack);
        assertThat(dentistBack.getSpecialtieses()).containsOnly(specialty);

        specialty.setDentistses(new HashSet<>());
        assertThat(specialty.getDentistses()).doesNotContain(dentistBack);
        assertThat(dentistBack.getSpecialtieses()).doesNotContain(specialty);
    }
}
