package com.example.houseofada.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI houseOfAdaOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("House of Ada API")
                        .version("1.0.0")
                        .description("""
                                REST API for House of Ada,
                                a fashion e-commerce platform.

                                Includes authentication, products,
                                cart, wishlist, orders, payments,
                                and admin management.
                                """)
                        .contact(new Contact()
                                .name("Abhay Phutela")
                                .url("https://github.com/Abhay-aroraa")));
    }
}