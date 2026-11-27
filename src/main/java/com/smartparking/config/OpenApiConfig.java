package com.smartparking.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI parkingOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Smart Parking Management System API")
                .version("1.0.0")
                .description("Bays, vehicles, sessions, reservations and utilisation reports for a city "
                        + "parking operator. Aligned with SDG 11 (Sustainable Cities and Communities).")
                .contact(new Contact().name("Smart Parking Team"))
                .license(new License().name("MIT")));
    }
}
