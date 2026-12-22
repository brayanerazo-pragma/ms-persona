package com.example.resilient_api.infrastructure.adapters.persistenceadapter;

import com.example.resilient_api.domain.model.Correo;
import com.example.resilient_api.domain.model.Persona;
import com.example.resilient_api.domain.model.ReportePendiente;
import com.example.resilient_api.domain.spi.ReportePendientePort;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
public class ReportePendienteAdapter implements ReportePendientePort {
    private final DatabaseClient database;

    public ReportePendienteAdapter(DatabaseClient database) {
        this.database = database;
    }

    /** Debe ejecutarse dentro de la transaccion que guarda la inscripcion. */
    Mono<Void> registrar(Long inscripcionId) {
        return database.sql("REPLACE INTO reportes_pendientes (inscripcion_id) VALUES (:id)")
                .bind("id", inscripcionId)
                .then();
    }

    @Override
    public Flux<ReportePendiente> porEnviar(int limite) {
        return database.sql("""
                        SELECT r.inscripcion_id, i.bootcamp_id, p.id AS persona_id, p.nombre, p.correo
                        FROM reportes_pendientes r
                        JOIN inscripciones i ON i.id = r.inscripcion_id
                        JOIN personas p ON p.id = i.persona_id
                        WHERE r.proximo_intento <= CURRENT_TIMESTAMP(3)
                        ORDER BY r.proximo_intento, r.inscripcion_id LIMIT :limite
                        """)
                .bind("limite", limite)
                .map((row, metadata) -> new ReportePendiente(row.get("inscripcion_id", Long.class),
                        row.get("bootcamp_id", Long.class),
                        new Persona(row.get("persona_id", Long.class), row.get("nombre", String.class),
                                new Correo(row.get("correo", String.class)))))
                .all()
                .collectList()
                .flatMapMany(Flux::fromIterable);
    }

    @Override
    public Mono<Void> marcarEntregado(Long inscripcionId) {
        return database.sql("DELETE FROM reportes_pendientes WHERE inscripcion_id = :id")
                .bind("id", inscripcionId)
                .then();
    }

    @Override
    public Mono<Void> marcarFallido(Long inscripcionId) {
        // MySQL asigna de izquierda a derecha: la espera usa el contador ya incrementado (maximo 15 s).
        return database.sql("""
                        UPDATE reportes_pendientes
                        SET intentos = intentos + 1,
                            proximo_intento = TIMESTAMPADD(SECOND, LEAST(intentos * 2, 15), CURRENT_TIMESTAMP(3))
                        WHERE inscripcion_id = :id
                        """)
                .bind("id", inscripcionId)
                .then();
    }
}
