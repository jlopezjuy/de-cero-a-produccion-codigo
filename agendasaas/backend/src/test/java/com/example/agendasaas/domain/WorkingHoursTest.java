package com.example.agendasaas.domain;

import static com.example.agendasaas.domain.CompanyTestSamples.*;
import static com.example.agendasaas.domain.EmployeeTestSamples.*;
import static com.example.agendasaas.domain.WorkingHoursTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.agendasaas.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class WorkingHoursTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(WorkingHours.class);
        WorkingHours workingHours1 = getWorkingHoursSample1();
        WorkingHours workingHours2 = new WorkingHours();
        assertThat(workingHours1).isNotEqualTo(workingHours2);

        workingHours2.setId(workingHours1.getId());
        assertThat(workingHours1).isEqualTo(workingHours2);

        workingHours2 = getWorkingHoursSample2();
        assertThat(workingHours1).isNotEqualTo(workingHours2);
    }

    @Test
    void companyTest() {
        WorkingHours workingHours = getWorkingHoursRandomSampleGenerator();
        Company companyBack = getCompanyRandomSampleGenerator();

        workingHours.setCompany(companyBack);
        assertThat(workingHours.getCompany()).isEqualTo(companyBack);

        workingHours.company(null);
        assertThat(workingHours.getCompany()).isNull();
    }

    @Test
    void employeeTest() {
        WorkingHours workingHours = getWorkingHoursRandomSampleGenerator();
        Employee employeeBack = getEmployeeRandomSampleGenerator();

        workingHours.setEmployee(employeeBack);
        assertThat(workingHours.getEmployee()).isEqualTo(employeeBack);

        workingHours.employee(null);
        assertThat(workingHours.getEmployee()).isNull();
    }
}
