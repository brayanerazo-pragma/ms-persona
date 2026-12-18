package com.example.resilient_api.infrastructure.entrypoints.router;

public final class PersonaPaths {
    public static final String PERSONAS = "/personas";
    public static final String PERSONA_POR_ID = PERSONAS + "/{id}";
    public static final String INSCRIPCIONES_POR_PERSONA = PERSONAS + "/{personaId}/inscripciones";

    private PersonaPaths() {
    }
}
