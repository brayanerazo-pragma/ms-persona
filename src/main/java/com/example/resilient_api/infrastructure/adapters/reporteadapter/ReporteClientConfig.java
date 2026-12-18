package com.example.resilient_api.infrastructure.adapters.reporteadapter;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class ReporteClientConfig {
    @Bean
    @Qualifier("reporteWebClient")
    public WebClient reporteWebClient(WebClient.Builder builder,
                                      @Value("${report-service.base-url}") String baseUrl) {
        return builder.baseUrl(baseUrl).build();
    }
}
