package com.example.dentalturnos.domain;

import static com.example.dentalturnos.domain.AppointmentTestSamples.*;
import static com.example.dentalturnos.domain.DentistTestSamples.*;
import static com.example.dentalturnos.domain.OfficeTestSamples.*;
import static com.example.dentalturnos.domain.PatientTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.dentalturnos.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class AppointmentTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(Appointment.class);
        Appointment appointment1 = getAppointmentSample1();
        Appointment appointment2 = new Appointment();
        assertThat(appointment1).isNotEqualTo(appointment2);

        appointment2.setId(appointment1.getId());
        assertThat(appointment1).isEqualTo(appointment2);

        appointment2 = getAppointmentSample2();
        assertThat(appointment1).isNotEqualTo(appointment2);
    }

    @Test
    void patientTest() {
        Appointment appointment = getAppointmentRandomSampleGenerator();
        Patient patientBack = getPatientRandomSampleGenerator();

        appointment.setPatient(patientBack);
        assertThat(appointment.getPatient()).isEqualTo(patientBack);

        appointment.patient(null);
        assertThat(appointment.getPatient()).isNull();
    }

    @Test
    void dentistTest() {
        Appointment appointment = getAppointmentRandomSampleGenerator();
        Dentist dentistBack = getDentistRandomSampleGenerator();

        appointment.setDentist(dentistBack);
        assertThat(appointment.getDentist()).isEqualTo(dentistBack);

        appointment.dentist(null);
        assertThat(appointment.getDentist()).isNull();
    }

    @Test
    void officeTest() {
        Appointment appointment = getAppointmentRandomSampleGenerator();
        Office officeBack = getOfficeRandomSampleGenerator();

        appointment.setOffice(officeBack);
        assertThat(appointment.getOffice()).isEqualTo(officeBack);

        appointment.office(null);
        assertThat(appointment.getOffice()).isNull();
    }
}
