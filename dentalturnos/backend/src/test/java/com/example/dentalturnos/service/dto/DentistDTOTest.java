package com.example.dentalturnos.service.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.dentalturnos.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class DentistDTOTest {

    @Test
    void dtoEqualsVerifier() throws Exception {
        TestUtil.equalsVerifier(DentistDTO.class);
        DentistDTO dentistDTO1 = new DentistDTO();
        dentistDTO1.setId(1L);
        DentistDTO dentistDTO2 = new DentistDTO();
        assertThat(dentistDTO1).isNotEqualTo(dentistDTO2);
        dentistDTO2.setId(dentistDTO1.getId());
        assertThat(dentistDTO1).isEqualTo(dentistDTO2);
        dentistDTO2.setId(2L);
        assertThat(dentistDTO1).isNotEqualTo(dentistDTO2);
        dentistDTO1.setId(null);
        assertThat(dentistDTO1).isNotEqualTo(dentistDTO2);
    }
}
