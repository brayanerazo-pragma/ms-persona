package com.example.resilient_api.infrastructure.entrypoints.config;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.infrastructure.entrypoints.filter.RouteRoleRule;
import com.example.resilient_api.infrastructure.entrypoints.router.PersonaPaths;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;

import java.util.Set;

@Configuration
public class PersonaRoleConfig {
    @Bean
    public RouteRoleRule listarPersonasRoleRule() {
        return new RouteRoleRule(HttpMethod.GET, PersonaPaths.PERSONAS, Set.of("ADMIN"),
                TechnicalMessage.ROL_NO_PERMITIDO);
    }
}
