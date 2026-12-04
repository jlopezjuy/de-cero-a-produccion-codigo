package com.example.agendasaas.domain;

import static com.example.agendasaas.domain.BranchTestSamples.*;
import static com.example.agendasaas.domain.CompanyTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.agendasaas.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class BranchTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(Branch.class);
        Branch branch1 = getBranchSample1();
        Branch branch2 = new Branch();
        assertThat(branch1).isNotEqualTo(branch2);

        branch2.setId(branch1.getId());
        assertThat(branch1).isEqualTo(branch2);

        branch2 = getBranchSample2();
        assertThat(branch1).isNotEqualTo(branch2);
    }

    @Test
    void companyTest() {
        Branch branch = getBranchRandomSampleGenerator();
        Company companyBack = getCompanyRandomSampleGenerator();

        branch.setCompany(companyBack);
        assertThat(branch.getCompany()).isEqualTo(companyBack);

        branch.company(null);
        assertThat(branch.getCompany()).isNull();
    }
}
