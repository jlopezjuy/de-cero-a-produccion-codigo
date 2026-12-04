package com.example.agendasaas.domain;

import static com.example.agendasaas.domain.CompanyTestSamples.*;
import static com.example.agendasaas.domain.EmployeeTestSamples.*;
import static com.example.agendasaas.domain.ServiceOfferingTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.agendasaas.web.rest.TestUtil;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ServiceOfferingTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(ServiceOffering.class);
        ServiceOffering serviceOffering1 = getServiceOfferingSample1();
        ServiceOffering serviceOffering2 = new ServiceOffering();
        assertThat(serviceOffering1).isNotEqualTo(serviceOffering2);

        serviceOffering2.setId(serviceOffering1.getId());
        assertThat(serviceOffering1).isEqualTo(serviceOffering2);

        serviceOffering2 = getServiceOfferingSample2();
        assertThat(serviceOffering1).isNotEqualTo(serviceOffering2);
    }

    @Test
    void companyTest() {
        ServiceOffering serviceOffering = getServiceOfferingRandomSampleGenerator();
        Company companyBack = getCompanyRandomSampleGenerator();

        serviceOffering.setCompany(companyBack);
        assertThat(serviceOffering.getCompany()).isEqualTo(companyBack);

        serviceOffering.company(null);
        assertThat(serviceOffering.getCompany()).isNull();
    }

    @Test
    void employeesTest() {
        ServiceOffering serviceOffering = getServiceOfferingRandomSampleGenerator();
        Employee employeeBack = getEmployeeRandomSampleGenerator();

        serviceOffering.addEmployees(employeeBack);
        assertThat(serviceOffering.getEmployeeses()).containsOnly(employeeBack);
        assertThat(employeeBack.getServiceses()).containsOnly(serviceOffering);

        serviceOffering.removeEmployees(employeeBack);
        assertThat(serviceOffering.getEmployeeses()).doesNotContain(employeeBack);
        assertThat(employeeBack.getServiceses()).doesNotContain(serviceOffering);

        serviceOffering.employeeses(new HashSet<>(Set.of(employeeBack)));
        assertThat(serviceOffering.getEmployeeses()).containsOnly(employeeBack);
        assertThat(employeeBack.getServiceses()).containsOnly(serviceOffering);

        serviceOffering.setEmployeeses(new HashSet<>());
        assertThat(serviceOffering.getEmployeeses()).doesNotContain(employeeBack);
        assertThat(employeeBack.getServiceses()).doesNotContain(serviceOffering);
    }
}
