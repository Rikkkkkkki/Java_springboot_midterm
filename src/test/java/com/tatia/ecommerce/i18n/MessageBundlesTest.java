package com.tatia.ecommerce.i18n;

import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

class MessageBundlesTest {

    private static final String GEORGIAN = "i18n/messages.properties";
    private static final String ENGLISH = "i18n/messages_en.properties";

    @Test
    void georgianAndEnglishDefineTheSameKeys() throws IOException {
        assertThat(load(ENGLISH).stringPropertyNames()).isEqualTo(load(GEORGIAN).stringPropertyNames());
    }

    @Test
    void messagesDoNotContainApostrophesBrokenByMessageFormat() throws IOException {
        for (String file : new String[]{GEORGIAN, ENGLISH}) {
            Properties messages = load(file);
            messages.stringPropertyNames().forEach(key ->
                    assertThat(messages.getProperty(key)).as("%s in %s", key, file).doesNotContain("'"));
        }
    }

    @Test
    void unknownLanguageFallsBackToGeorgian() {
        ResourceBundleMessageSource source = new ResourceBundleMessageSource();
        source.setBasename("i18n/messages");
        source.setDefaultEncoding("UTF-8");
        source.setFallbackToSystemLocale(false);

        assertThat(source.getMessage("error.title.404", null, Locale.GERMAN)).isEqualTo("ვერ მოიძებნა");
        assertThat(source.getMessage("error.title.404", null, Locale.ENGLISH)).isEqualTo("Not Found");
    }

    private static Properties load(String path) throws IOException {
        Properties properties = new Properties();
        try (InputStream in = MessageBundlesTest.class.getClassLoader().getResourceAsStream(path)) {
            assertThat(in).as(path).isNotNull();
            properties.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        return properties;
    }
}
