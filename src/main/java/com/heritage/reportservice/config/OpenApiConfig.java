package com.heritage.reportservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI heritageReportOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Heritage Report Service")
                        .description("Hybrid Sync API for Reporting")
                        .version("1.0"));
    }

}