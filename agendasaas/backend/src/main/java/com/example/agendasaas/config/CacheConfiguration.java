package com.example.agendasaas.config;

import java.time.Duration;
import org.ehcache.config.builders.*;
import org.ehcache.jsr107.Eh107Configuration;
import org.hibernate.cache.jcache.ConfigSettings;
import org.springframework.boot.cache.autoconfigure.JCacheManagerCustomizer;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tech.jhipster.config.JHipsterProperties;

@Configuration
@EnableCaching
public class CacheConfiguration {

    private final javax.cache.configuration.Configuration<Object, Object> jcacheConfiguration;

    public CacheConfiguration(JHipsterProperties jHipsterProperties) {
        var ehcache = jHipsterProperties.getCache().getEhcache();

        jcacheConfiguration = Eh107Configuration.fromEhcacheCacheConfiguration(
            CacheConfigurationBuilder.newCacheConfigurationBuilder(
                Object.class,
                Object.class,
                ResourcePoolsBuilder.heap(ehcache.getMaxEntries())
            )
                .withExpiry(ExpiryPolicyBuilder.timeToLiveExpiration(Duration.ofSeconds(ehcache.getTimeToLiveSeconds())))
                .build()
        );
    }

    @Bean
    public HibernatePropertiesCustomizer hibernatePropertiesCustomizer(javax.cache.CacheManager cacheManager) {
        return hibernateProperties -> hibernateProperties.put(ConfigSettings.CACHE_MANAGER, cacheManager);
    }

    @Bean
    public JCacheManagerCustomizer cacheManagerCustomizer() {
        return cm -> {
            createCache(cm, com.example.agendasaas.repository.UserRepository.USERS_BY_LOGIN_CACHE);
            createCache(cm, com.example.agendasaas.repository.UserRepository.USERS_BY_EMAIL_CACHE);
            createCache(cm, com.example.agendasaas.domain.User.class.getName());
            createCache(cm, com.example.agendasaas.domain.Authority.class.getName());
            createCache(cm, com.example.agendasaas.domain.User.class.getName() + ".authorities");
            createCache(cm, com.example.agendasaas.domain.Company.class.getName());
            createCache(cm, com.example.agendasaas.domain.Membership.class.getName());
            createCache(cm, com.example.agendasaas.domain.Branch.class.getName());
            createCache(cm, com.example.agendasaas.domain.Employee.class.getName());
            createCache(cm, com.example.agendasaas.domain.Employee.class.getName() + ".serviceses");
            createCache(cm, com.example.agendasaas.domain.ServiceOffering.class.getName());
            createCache(cm, com.example.agendasaas.domain.ServiceOffering.class.getName() + ".employeeses");
            createCache(cm, com.example.agendasaas.domain.WorkingHours.class.getName());
            createCache(cm, com.example.agendasaas.domain.Customer.class.getName());
            createCache(cm, com.example.agendasaas.domain.Booking.class.getName());
            // jhipster-needle-ehcache-add-entry
        };
    }

    private void createCache(javax.cache.CacheManager cm, String cacheName) {
        javax.cache.Cache<Object, Object> cache = cm.getCache(cacheName);
        if (cache != null) {
            cache.clear();
        } else {
            cm.createCache(cacheName, jcacheConfiguration);
        }
    }
}
