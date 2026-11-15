package com.tatia.ecommerce.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI ecommerceOpenApi() {
        return new OpenAPI().info(new Info()
                .title("E-Commerce Backend API")
                .version("1.0.0")
                .description("""
                        REST API for managing users, product categories, products (with image upload) and orders.
                        Product listing supports server-side pagination, sorting, searching and filtering.""")
                .contact(new Contact().name("Tatia")));
    }
}
