package com.tatia.ecommerce.controller;

import com.tatia.ecommerce.config.LocaleConfig;
import com.tatia.ecommerce.config.SecurityConfig;
import com.tatia.ecommerce.i18n.Messages;
import com.tatia.ecommerce.security.SecurityErrorHandler;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;

/** Beans that @WebMvcTest slices do not pick up on their own but every controller test needs. */
@TestConfiguration
@Import({SecurityConfig.class, SecurityErrorHandler.class, LocaleConfig.class, Messages.class})
public class WebLayerTestConfig {
}
