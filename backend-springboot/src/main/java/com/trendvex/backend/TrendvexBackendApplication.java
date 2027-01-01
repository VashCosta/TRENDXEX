package com.trendvex.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;
import com.trendvex.backend.config.TrendvexProperties;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties(TrendvexProperties.class)
public class TrendvexBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(TrendvexBackendApplication.class, args);
    }
}
