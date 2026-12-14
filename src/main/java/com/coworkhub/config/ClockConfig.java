package com.coworkhub.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class ClockConfig {

    public static final String UTC_CLOCK = "utcClock";

    /** Reloj del negocio: horarios de sedes, reservas y cancelaciones (RN-03, RN-08). */
    @Bean
    @Primary
    public Clock clock(@Value("${coworkhub.time-zone:America/Bogota}") String zone) {
        return Clock.system(ZoneId.of(zone));
    }

    /** Reloj en UTC para emitir y validar los JWT. */
    @Bean(UTC_CLOCK)
    public Clock utcClock() {
        return Clock.systemUTC();
    }
}