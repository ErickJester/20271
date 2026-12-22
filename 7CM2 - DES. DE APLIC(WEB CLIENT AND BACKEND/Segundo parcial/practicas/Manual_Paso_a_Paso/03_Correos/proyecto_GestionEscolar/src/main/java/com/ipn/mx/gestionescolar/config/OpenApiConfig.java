package com.ipn.mx.gestionescolar.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI().info(new Info()
                .title("Gestión Escolar: envío de correos")
                .version("1.0.0")
                .description("API REST para enviar correos electrónicos con archivos adjuntos mediante el SMTP de Gmail."));
    }
}
