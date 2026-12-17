package com.example.resilient_api.application.config;

import com.example.resilient_api.domain.spi.PersonaPersistencePort;
import com.example.resilient_api.domain.usecase.ConsultarPersonaUseCase;
import com.example.resilient_api.domain.usecase.RegistrarPersonaUseCase;
import com.example.resilient_api.domain.usecase.ListarPersonasUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UseCasesConfig {
    @Bean
    public RegistrarPersonaUseCase registrarPersonaUseCase(PersonaPersistencePort persistence) {
        return new RegistrarPersonaUseCase(persistence);
    }

    @Bean
    public ConsultarPersonaUseCase consultarPersonaUseCase(PersonaPersistencePort persistence) {
        return new ConsultarPersonaUseCase(persistence);
    }

    @Bean
    public ListarPersonasUseCase listarPersonasUseCase(PersonaPersistencePort persistence) {
        return new ListarPersonasUseCase(persistence);
    }
}
