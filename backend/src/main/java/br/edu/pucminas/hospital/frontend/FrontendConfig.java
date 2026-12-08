package br.edu.pucminas.hospital.frontend;

import java.nio.file.Path;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Servico local das telas existentes, com a API na mesma origem. Execute a partir de backend/. */
@Configuration
public class FrontendConfig implements WebMvcConfigurer {
    @Override public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String local = Path.of("..", "frontend").toAbsolutePath().normalize().toUri().toString();
        registry.addResourceHandler("/ui/**").addResourceLocations(local.endsWith("/") ? local : local + "/");
    }
}
