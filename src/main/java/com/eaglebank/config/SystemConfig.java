package com.eaglebank.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SystemConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
