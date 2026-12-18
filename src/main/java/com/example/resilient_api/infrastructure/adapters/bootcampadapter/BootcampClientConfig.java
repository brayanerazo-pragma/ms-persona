package com.example.resilient_api.infrastructure.adapters.bootcampadapter;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class BootcampClientConfig {
    @Bean
    @Qualifier("bootcampWebClient")
    public WebClient bootcampWebClient(WebClient.Builder builder,
                                       @Value("${bootcamp-service.base-url}") String baseUrl) {
        return builder.baseUrl(baseUrl).build();
    }
}
