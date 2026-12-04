package com.example.agendasaas.domain;

import static com.example.agendasaas.domain.BookingTestSamples.*;
import static com.example.agendasaas.domain.BranchTestSamples.*;
import static com.example.agendasaas.domain.CompanyTestSamples.*;
import static com.example.agendasaas.domain.CustomerTestSamples.*;
import static com.example.agendasaas.domain.EmployeeTestSamples.*;
import static com.example.agendasaas.domain.ServiceOfferingTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.agendasaas.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class BookingTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(Booking.class);
        Booking booking1 = getBookingSample1();
        Booking booking2 = new Booking();
        assertThat(booking1).isNotEqualTo(booking2);

        booking2.setId(booking1.getId());
        assertThat(booking1).isEqualTo(booking2);

        booking2 = getBookingSample2();
        assertThat(booking1).isNotEqualTo(booking2);
    }

    @Test
    void companyTest() {
        Booking booking = getBookingRandomSampleGenerator();
        Company companyBack = getCompanyRandomSampleGenerator();

        booking.setCompany(companyBack);
        assertThat(booking.getCompany()).isEqualTo(companyBack);

        booking.company(null);
        assertThat(booking.getCompany()).isNull();
    }

    @Test
    void branchTest() {
        Booking booking = getBookingRandomSampleGenerator();
        Branch branchBack = getBranchRandomSampleGenerator();

        booking.setBranch(branchBack);
        assertThat(booking.getBranch()).isEqualTo(branchBack);

        booking.branch(null);
        assertThat(booking.getBranch()).isNull();
    }

    @Test
    void employeeTest() {
        Booking booking = getBookingRandomSampleGenerator();
        Employee employeeBack = getEmployeeRandomSampleGenerator();

        booking.setEmployee(employeeBack);
        assertThat(booking.getEmployee()).isEqualTo(employeeBack);

        booking.employee(null);
        assertThat(booking.getEmployee()).isNull();
    }

    @Test
    void serviceTest() {
        Booking booking = getBookingRandomSampleGenerator();
        ServiceOffering serviceOfferingBack = getServiceOfferingRandomSampleGenerator();

        booking.setService(serviceOfferingBack);
        assertThat(booking.getService()).isEqualTo(serviceOfferingBack);

        booking.service(null);
        assertThat(booking.getService()).isNull();
    }

    @Test
    void customerTest() {
        Booking booking = getBookingRandomSampleGenerator();
        Customer customerBack = getCustomerRandomSampleGenerator();

        booking.setCustomer(customerBack);
        assertThat(booking.getCustomer()).isEqualTo(customerBack);

        booking.customer(null);
        assertThat(booking.getCustomer()).isNull();
    }
}
