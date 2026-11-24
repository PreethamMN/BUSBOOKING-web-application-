package com.transitflow;

import com.transitflow.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class TransitFlowApplication {

    public static void main(String[] args) {
        SpringApplication.run(TransitFlowApplication.class, args);
    }
}
