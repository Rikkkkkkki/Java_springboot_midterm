package com.tatia.ecommerce.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.HeaderParameter;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;

import java.util.List;
import java.util.Locale;

@Configuration
public class OpenApiConfig {

    private static final String BASIC_AUTH = "basicAuth";

    @Bean
    public OpenAPI ecommerceOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("E-Commerce Backend API")
                        .version("1.0.0")
                        .description("""
                                REST API for managing users, product categories, products (with image upload) and orders.
                                Product listing supports server-side pagination, sorting, searching and filtering.

                                **Authentication:** HTTP Basic with the email and password of a registered user.
                                Reading products and categories, and registering (POST /api/users) are public.
                                Every other endpoint requires authentication: click **Authorize** and enter your credentials.

                                **Language:** messages are returned in Georgian (ka) by default. Send `Accept-Language: en`
                                (or pick it in the Accept-Language field of an operation) for English.""")
                        .contact(new Contact().name("Tatia")))
                .components(new Components().addSecuritySchemes(BASIC_AUTH,
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("basic")))
                .addSecurityItem(new SecurityRequirement().addList(BASIC_AUTH));
    }

    @Bean
    public OperationCustomizer acceptLanguageHeader() {
        List<String> languages = LocaleConfig.SUPPORTED_LOCALES.stream().map(Locale::getLanguage).toList();
        return (operation, handlerMethod) -> operation.addParametersItem(new HeaderParameter()
                .name(HttpHeaders.ACCEPT_LANGUAGE)
                .description("Language of messages in the response: ka (Georgian, default) or en (English)")
                .required(false)
                .schema(new StringSchema()._enum(languages)._default(LocaleConfig.GEORGIAN.getLanguage())));
    }
}
