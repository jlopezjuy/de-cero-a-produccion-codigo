package com.example.agendasaas.domain;

import static com.example.agendasaas.domain.CompanyTestSamples.*;
import static com.example.agendasaas.domain.MembershipTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.agendasaas.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class MembershipTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(Membership.class);
        Membership membership1 = getMembershipSample1();
        Membership membership2 = new Membership();
        assertThat(membership1).isNotEqualTo(membership2);

        membership2.setId(membership1.getId());
        assertThat(membership1).isEqualTo(membership2);

        membership2 = getMembershipSample2();
        assertThat(membership1).isNotEqualTo(membership2);
    }

    @Test
    void companyTest() {
        Membership membership = getMembershipRandomSampleGenerator();
        Company companyBack = getCompanyRandomSampleGenerator();

        membership.setCompany(companyBack);
        assertThat(membership.getCompany()).isEqualTo(companyBack);

        membership.company(null);
        assertThat(membership.getCompany()).isNull();
    }
}
