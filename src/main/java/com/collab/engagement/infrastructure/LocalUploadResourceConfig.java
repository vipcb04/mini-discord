package com.collab.engagement.infrastructure;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

@Configuration
public class LocalUploadResourceConfig implements WebMvcConfigurer {
    private final String location;

    public LocalUploadResourceConfig(@Value("${engagement.storage.local-dir:./uploads}") String localDir) {
        this.location = Path.of(localDir).toAbsolutePath().normalize().toUri().toString();
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(location);
    }
}
