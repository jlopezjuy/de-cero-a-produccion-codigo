package com.example.dentalturnos.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The application's source of time. Code that needs "now" takes a {@link Clock} so tests can fix it.
 */
@Configuration
public class ClockConfiguration {

    /** The clinic's time zone: availability windows are wall-clock times in it, and "a day" means a day in it. */
    @Bean
    public ZoneId clinicZone(@Value("${dentalturnos.clinic-zone:America/Argentina/Buenos_Aires}") String zone) {
        return ZoneId.of(zone);
    }

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
