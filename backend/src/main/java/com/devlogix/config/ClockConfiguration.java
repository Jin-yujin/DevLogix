package com.devlogix.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class ClockConfiguration {
    @Bean
    public Clock devlogixClock() {
        return Clock.system(ZoneId.of("Asia/Seoul"));
    }
}
