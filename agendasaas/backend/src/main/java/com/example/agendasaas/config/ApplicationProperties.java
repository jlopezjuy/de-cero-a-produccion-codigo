package com.example.agendasaas.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Properties specific to Agendasaas.
 * <p>
 * Properties are configured in the {@code application.yml} file.
 * See {@link tech.jhipster.config.JHipsterProperties} for a good example.
 */
@ConfigurationProperties(prefix = "application", ignoreUnknownFields = false)
public class ApplicationProperties {

    private final Liquibase liquibase = new Liquibase();

    private final Tenancy tenancy = new Tenancy();

    // jhipster-needle-application-properties-property

    public Liquibase getLiquibase() {
        return liquibase;
    }

    public Tenancy getTenancy() {
        return tenancy;
    }

    // jhipster-needle-application-properties-property-getter

    public static class Liquibase {

        private Boolean asyncStart = true;

        public Boolean getAsyncStart() {
            return asyncStart;
        }

        public void setAsyncStart(Boolean asyncStart) {
            this.asyncStart = asyncStart;
        }
    }

    public static class Tenancy {

        /** When true, sessions without a JWT see every tenant (root). Only for tests. */
        private boolean unauthenticatedIsRoot = false;

        public boolean isUnauthenticatedIsRoot() {
            return unauthenticatedIsRoot;
        }

        public void setUnauthenticatedIsRoot(boolean unauthenticatedIsRoot) {
            this.unauthenticatedIsRoot = unauthenticatedIsRoot;
        }
    }

    // jhipster-needle-application-properties-property-class
}
