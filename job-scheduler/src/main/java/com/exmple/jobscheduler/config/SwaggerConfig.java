package com.example.jobscheduler.config;

import io.swagger.v3.oas.models.*;
import io.swagger.v3.oas.models.info.*;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Job Scheduler API")
                        .description("Distributed Job Scheduling System — supports CRON and ONE_TIME jobs with retry, " +
                                "execution history, and health monitoring")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Job Scheduler Team")
                                .email("dev@example.com"))
                        .license(new License().name("MIT")))
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("Local Development"),
                        new Server().url("http://app:8080").description("Docker")
                ));
    }
}
