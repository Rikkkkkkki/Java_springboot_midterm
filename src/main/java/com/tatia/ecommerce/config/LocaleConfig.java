package com.tatia.ecommerce.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

import java.util.List;
import java.util.Locale;

@Configuration
public class LocaleConfig {

    public static final Locale GEORGIAN = Locale.of("ka");
    public static final List<Locale> SUPPORTED_LOCALES = List.of(GEORGIAN, Locale.ENGLISH);

    /**
     * Picks the language from the Accept-Language header (e.g. "en", "en-US", "ka").
     * Missing or unsupported languages fall back to Georgian, the primary language of the API.
     * The bean name must be "localeResolver" for DispatcherServlet to use it.
     */
    @Bean
    public LocaleResolver localeResolver() {
        AcceptHeaderLocaleResolver resolver = new AcceptHeaderLocaleResolver();
        resolver.setSupportedLocales(SUPPORTED_LOCALES);
        resolver.setDefaultLocale(GEORGIAN);
        return resolver;
    }
}
