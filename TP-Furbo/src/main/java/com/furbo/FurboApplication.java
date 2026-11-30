package com.furbo;

import com.furbo.config.HomeProperties;
import com.furbo.config.PlayersSyncSchedulerProperties;
import com.furbo.config.ScraperProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({ScraperProperties.class, PlayersSyncSchedulerProperties.class, HomeProperties.class})
public class FurboApplication {
    public static void main(String[] args) {
        SpringApplication.run(FurboApplication.class, args);
    }
}
