package com.zhipin.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final UploadProperties uploadProperties;

    public WebMvcConfig(UploadProperties uploadProperties) {
        this.uploadProperties = uploadProperties;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String configuredPath = uploadProperties.getPath();
        String absoluteUploadPath;

        Path configured = Paths.get(configuredPath);
        if (configured.isAbsolute()) {
            absoluteUploadPath = configuredPath;
        } else {
            String appHome = System.getProperty("user.dir");
            absoluteUploadPath = Paths.get(appHome, configuredPath).toAbsolutePath().toString();
        }

        try {
            Path basePath = Paths.get(absoluteUploadPath);
            if (!Files.exists(basePath)) {
                Files.createDirectories(basePath);
            }
            Path avatarPath = Paths.get(absoluteUploadPath + File.separator + "avatar");
            if (!Files.exists(avatarPath)) {
                Files.createDirectories(avatarPath);
            }
            Path resumePath = Paths.get(absoluteUploadPath + File.separator + "resume");
            if (!Files.exists(resumePath)) {
                Files.createDirectories(resumePath);
            }
        } catch (IOException e) {
            System.err.println("Failed to create upload directories: " + e.getMessage());
        }

        absoluteUploadPath = absoluteUploadPath + File.separator;
        String resourceLocation = "file:" + absoluteUploadPath;
        String resourcePattern = uploadProperties.getUrlPrefix() + "/**";

        registry.addResourceHandler(resourcePattern)
                .addResourceLocations(resourceLocation)
                .setCachePeriod(0);
    }
}
