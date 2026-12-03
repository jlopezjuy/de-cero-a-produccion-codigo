package com.example.dentalturnos.domain;

import static com.example.dentalturnos.domain.DentistTestSamples.*;
import static com.example.dentalturnos.domain.SpecialtyTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.dentalturnos.web.rest.TestUtil;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DentistTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(Dentist.class);
        Dentist dentist1 = getDentistSample1();
        Dentist dentist2 = new Dentist();
        assertThat(dentist1).isNotEqualTo(dentist2);

        dentist2.setId(dentist1.getId());
        assertThat(dentist1).isEqualTo(dentist2);

        dentist2 = getDentistSample2();
        assertThat(dentist1).isNotEqualTo(dentist2);
    }

    @Test
    void specialtiesTest() {
        Dentist dentist = getDentistRandomSampleGenerator();
        Specialty specialtyBack = getSpecialtyRandomSampleGenerator();

        dentist.addSpecialties(specialtyBack);
        assertThat(dentist.getSpecialtieses()).containsOnly(specialtyBack);

        dentist.removeSpecialties(specialtyBack);
        assertThat(dentist.getSpecialtieses()).doesNotContain(specialtyBack);

        dentist.specialtieses(new HashSet<>(Set.of(specialtyBack)));
        assertThat(dentist.getSpecialtieses()).containsOnly(specialtyBack);

        dentist.setSpecialtieses(new HashSet<>());
        assertThat(dentist.getSpecialtieses()).doesNotContain(specialtyBack);
    }
}
