package com.example.agendasaas.domain;

import static com.example.agendasaas.domain.BranchTestSamples.*;
import static com.example.agendasaas.domain.CompanyTestSamples.*;
import static com.example.agendasaas.domain.EmployeeTestSamples.*;
import static com.example.agendasaas.domain.ServiceOfferingTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.agendasaas.web.rest.TestUtil;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class EmployeeTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(Employee.class);
        Employee employee1 = getEmployeeSample1();
        Employee employee2 = new Employee();
        assertThat(employee1).isNotEqualTo(employee2);

        employee2.setId(employee1.getId());
        assertThat(employee1).isEqualTo(employee2);

        employee2 = getEmployeeSample2();
        assertThat(employee1).isNotEqualTo(employee2);
    }

    @Test
    void companyTest() {
        Employee employee = getEmployeeRandomSampleGenerator();
        Company companyBack = getCompanyRandomSampleGenerator();

        employee.setCompany(companyBack);
        assertThat(employee.getCompany()).isEqualTo(companyBack);

        employee.company(null);
        assertThat(employee.getCompany()).isNull();
    }

    @Test
    void branchTest() {
        Employee employee = getEmployeeRandomSampleGenerator();
        Branch branchBack = getBranchRandomSampleGenerator();

        employee.setBranch(branchBack);
        assertThat(employee.getBranch()).isEqualTo(branchBack);

        employee.branch(null);
        assertThat(employee.getBranch()).isNull();
    }

    @Test
    void servicesTest() {
        Employee employee = getEmployeeRandomSampleGenerator();
        ServiceOffering serviceOfferingBack = getServiceOfferingRandomSampleGenerator();

        employee.addServices(serviceOfferingBack);
        assertThat(employee.getServiceses()).containsOnly(serviceOfferingBack);

        employee.removeServices(serviceOfferingBack);
        assertThat(employee.getServiceses()).doesNotContain(serviceOfferingBack);

        employee.serviceses(new HashSet<>(Set.of(serviceOfferingBack)));
        assertThat(employee.getServiceses()).containsOnly(serviceOfferingBack);

        employee.setServiceses(new HashSet<>());
        assertThat(employee.getServiceses()).doesNotContain(serviceOfferingBack);
    }
}
