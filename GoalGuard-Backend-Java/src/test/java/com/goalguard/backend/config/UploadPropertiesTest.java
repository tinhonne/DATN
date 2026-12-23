package com.goalguard.backend.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.util.unit.DataSize;

import static org.assertj.core.api.Assertions.assertThat;

class UploadPropertiesTest {
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
        .withInitializer(new ConfigDataApplicationContextInitializer())
        .withUserConfiguration(PropertiesConfiguration.class);

    @Test
    void readsTheSharedSettingsFromApplicationProperties() {
        contextRunner.withPropertyValues("GOALGUARD_UPLOAD_TIMEOUT_MS=12000",
                "GOALGUARD_MAX_FILE_SIZE=5MB",
                "GOALGUARD_FIREBASE_STORAGE_ENDPOINT=http://127.0.0.1:9299",
                "GOALGUARD_FIREBASE_STORAGE_BUCKET=demo-test.appspot.com")
            .run(context -> {
                assertThat(context).hasNotFailed();
                var properties = context.getBean(UploadProperties.class);
                assertThat(properties.timeoutMs()).isEqualTo(12000);
                assertThat(properties.maxFileSize()).isEqualTo(DataSize.ofMegabytes(5));
                assertThat(properties.firebaseEndpoint()).isEqualTo("http://127.0.0.1:9299");
                assertThat(properties.firebaseBucket()).isEqualTo("demo-test.appspot.com");
                assertThat(context.getEnvironment().getProperty("spring.servlet.multipart.max-file-size")).isEqualTo("5MB");
            });
    }

    @Test
    void rejectsNonPositiveTimeout() {
        contextRunner.withPropertyValues("GOALGUARD_UPLOAD_TIMEOUT_MS=0")
            .run(context -> assertThat(context).hasFailed());
    }

    @TestConfiguration(proxyBeanMethods = false)
    @EnableConfigurationProperties(UploadProperties.class)
    static class PropertiesConfiguration {
    }
}
