package com.example.resilient_api.application.config;

import com.example.resilient_api.domain.spi.BootcampConsultaPort;
import com.example.resilient_api.domain.spi.InscripcionPersistencePort;
import com.example.resilient_api.domain.spi.PersonaPersistencePort;
import com.example.resilient_api.domain.spi.ReporteInscripcionPort;
import com.example.resilient_api.domain.spi.ReportePendientePort;
import com.example.resilient_api.domain.usecase.EntregarReportesUseCase;
import com.example.resilient_api.domain.usecase.InscribirPersonaUseCase;
import com.example.resilient_api.domain.usecase.ConsultarPersonaUseCase;
import com.example.resilient_api.domain.usecase.RegistrarPersonaUseCase;
import com.example.resilient_api.domain.usecase.ListarPersonasUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

import java.time.Clock;
import java.time.ZoneId;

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
    public Clock clockBogota() {
        return Clock.system(ZoneId.of("America/Bogota"));
    }

    @Bean
    public InscribirPersonaUseCase inscribirPersonaUseCase(PersonaPersistencePort personas,
                                                           BootcampConsultaPort bootcamps,
                                                           InscripcionPersistencePort inscripciones,
                                                           Clock clock) {
        return new InscribirPersonaUseCase(personas, bootcamps, inscripciones, clock);
    }

    @Bean
    public EntregarReportesUseCase entregarReportesUseCase(ReportePendientePort pendientes,
                                                           ReporteInscripcionPort reporte) {
        return new EntregarReportesUseCase(pendientes, reporte);
    }

    @Bean
    public ListarPersonasUseCase listarPersonasUseCase(PersonaPersistencePort persistence) {
        return new ListarPersonasUseCase(persistence);
    }
}
