package com.example.resilient_api.infrastructure.adapters.persistenceadapter;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.model.Bootcamp;
import com.example.resilient_api.domain.model.Inscripcion;
import com.example.resilient_api.domain.spi.InscripcionPersistencePort;
import com.example.resilient_api.infrastructure.adapters.persistenceadapter.mapper.InscripcionEntityMapper;
import com.example.resilient_api.infrastructure.adapters.persistenceadapter.repository.InscripcionRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;

@Component
public class InscripcionPersistenceAdapter implements InscripcionPersistencePort {
    private static final String BLOQUEAR_PERSONA = "SELECT id FROM personas WHERE id = :id FOR UPDATE";

    private final InscripcionRepository repository;
    private final InscripcionEntityMapper mapper;
    private final DatabaseClient database;
    private final TransactionalOperator transaction;
    private final ReportePendienteAdapter pendientes;

    public InscripcionPersistenceAdapter(InscripcionRepository repository, InscripcionEntityMapper mapper,
                                         DatabaseClient database, TransactionalOperator transaction,
                                         ReportePendienteAdapter pendientes) {
        this.repository = repository;
        this.mapper = mapper;
        this.database = database;
        this.transaction = transaction;
        this.pendientes = pendientes;
    }

    @Override
    public Mono<List<Inscripcion>> inscribir(Long personaId, List<Bootcamp> solicitados, LocalDate hoy,
                                             Consumer<List<Bootcamp>> validadorActivas) {
        Mono<List<Inscripcion>> operacion = bloquearPersona(personaId)
                .then(Mono.defer(() -> repository.activas(personaId, hoy)
                        .map(mapper::toBootcamp)
                        .collectList()))
                .doOnNext(validadorActivas)
                .thenMany(Flux.defer(() -> repository.saveAll(solicitados.stream()
                        .map(bootcamp -> mapper.toNewEntity(new Inscripcion(null, personaId, bootcamp)))
                        .toList())))
                .map(mapper::toDomain)
                .concatMap(inscripcion -> pendientes.registrar(inscripcion.id()).thenReturn(inscripcion))
                .collectList();
        return transaction.transactional(operacion)
                .onErrorMap(DuplicateKeyException.class,
                        ex -> new BusinessException(TechnicalMessage.INSCRIPCION_DUPLICADA));
    }

    private Mono<Long> bloquearPersona(Long personaId) {
        return database.sql(BLOQUEAR_PERSONA).bind("id", personaId)
                .map(row -> row.get("id", Long.class)).one()
                .switchIfEmpty(Mono.error(new BusinessException(TechnicalMessage.PERSONA_NO_ENCONTRADA)));
    }
}
