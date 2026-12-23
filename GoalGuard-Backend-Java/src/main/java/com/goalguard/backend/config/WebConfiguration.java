package com.goalguard.backend.config;

import java.nio.file.Path;
import java.util.Arrays;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.UrlHandlerFilter;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@EnableConfigurationProperties(UploadProperties.class)
public class WebConfiguration implements WebMvcConfigurer {
    private final String[] allowedOrigins;
    private final Path uploadRoot;
    private final Path legacyPublicRoot;

    public WebConfiguration(@Value("${goalguard.allowed-origin-patterns}") String allowedOrigins,
                            @Value("${goalguard.upload-root}") String uploadRoot,
                            @Value("${goalguard.legacy-public-root}") String legacyPublicRoot) {
        this.allowedOrigins = Arrays.stream(allowedOrigins.split(","))
            .map(String::trim)
            .filter(origin -> !origin.isEmpty())
            .toArray(String[]::new);
        this.uploadRoot = Path.of(uploadRoot);
        this.legacyPublicRoot = Path.of(legacyPublicRoot);
    }

    @Bean
    UrlHandlerFilter legacyApiPaths() {
        return UrlHandlerFilter.trailingSlashHandler("/api/**").wrapRequest().build();
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
            .allowedOriginPatterns(allowedOrigins)
            .allowedMethods("GET", "HEAD", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
            .allowedHeaders("*");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**").addResourceLocations(
            directoryLocation(uploadRoot), directoryLocation(legacyPublicRoot), "classpath:/static/");
    }

    private String directoryLocation(Path path) {
        String uri = path.toAbsolutePath().normalize().toUri().toString();
        return uri.endsWith("/") ? uri : uri + "/";
    }
}
