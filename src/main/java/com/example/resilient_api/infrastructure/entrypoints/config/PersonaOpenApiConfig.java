package com.example.resilient_api.infrastructure.entrypoints.config;

import com.example.resilient_api.infrastructure.entrypoints.dto.InscribirPersonaRequest;
import com.example.resilient_api.infrastructure.entrypoints.dto.InscripcionesResponse;
import com.example.resilient_api.infrastructure.entrypoints.dto.PersonaResponse;
import com.example.resilient_api.infrastructure.entrypoints.dto.PersonasPageResponse;
import com.example.resilient_api.infrastructure.entrypoints.dto.RegistrarPersonaRequest;
import com.example.resilient_api.infrastructure.entrypoints.router.PersonaPaths;
import com.example.resilient_api.infrastructure.entrypoints.util.APIResponse;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.util.List;

@Configuration
public class PersonaOpenApiConfig {
    private static final String PERSONAS_TAG = "Personas";
    private static final String API_RESPONSE_SCHEMA = "APIResponse";
    private static final String OK = "200";
    private static final String BAD_REQUEST = "400";
    private static final String INTERNAL_SERVER_ERROR = "500";
    private static final String ERROR_INTERNO = "Error interno";

    @Bean
    public OpenApiCustomizer personaOpenApi() {
        return openApi -> {
            if (openApi.getComponents() == null) {
                openApi.setComponents(new Components());
            }
            ModelConverters converters = ModelConverters.getInstance();
            for (Class<?> type : List.of(RegistrarPersonaRequest.class, PersonaResponse.class, PersonasPageResponse.class, APIResponse.class,
                    InscribirPersonaRequest.class, InscripcionesResponse.class)) {
                converters.readAll(type).forEach(openApi.getComponents()::addSchemas);
            }
            Operation register = new Operation()
                    .operationId("registrarPersona")
                    .tags(List.of(PERSONAS_TAG))
                    .summary("Registrar una persona")
                    .description("Operacion publica sin autenticacion. Nombre y correo se recortan; "
                            + "el correo es unico distinguiendo mayusculas y solo se valida su formato.")
                    .requestBody(new RequestBody().required(true)
                            .content(json(new Schema<>().$ref("#/components/schemas/RegistrarPersonaRequest"))))
                    .responses(new ApiResponses()
                            .addApiResponse("201", response("Persona registrada", "PersonaResponse"))
                            .addApiResponse(BAD_REQUEST, response("Solicitud invalida", API_RESPONSE_SCHEMA))
                            .addApiResponse("409", response("Correo duplicado", API_RESPONSE_SCHEMA))
                            .addApiResponse(INTERNAL_SERVER_ERROR, response(ERROR_INTERNO, API_RESPONSE_SCHEMA)));
            Operation consult = new Operation()
                    .operationId("consultarPersonaPorId")
                    .tags(List.of(PERSONAS_TAG))
                    .summary("Consultar una persona por ID")
                    .description("Operacion publica sin autenticacion; expone nombre y correo de la persona.")
                    .addParametersItem(new Parameter().name("id").in("path").required(true)
                            .description("Identificador entero positivo de 64 bits")
                            .schema(new IntegerSchema().format("int64").minimum(BigDecimal.ONE)))
                    .responses(new ApiResponses()
                            .addApiResponse(OK, response("Persona encontrada", "PersonaResponse"))
                            .addApiResponse(BAD_REQUEST, response("Identificador invalido", API_RESPONSE_SCHEMA))
                            .addApiResponse("404", response("Persona no encontrada", API_RESPONSE_SCHEMA))
                            .addApiResponse(INTERNAL_SERVER_ERROR, response(ERROR_INTERNO, API_RESPONSE_SCHEMA)));
            openApi.path(PersonaPaths.PERSONA_POR_ID, new PathItem().get(consult));
            Operation list = new Operation()
                    .operationId("listarPersonas")
                    .tags(List.of(PERSONAS_TAG))
                    .summary("Listar personas")
                    .description("Simulacion de rol mediante cabecera; no autentica al usuario. Expone nombre y correo. "
                            + "Orden por ID ascendente, sin filtros. Una pagina vacia devuelve personas vacia.")
                    .addParametersItem(new Parameter().name("page").in("query")
                            .description("Numero de pagina desde 0; entero de 32 bits")
                            .schema(new IntegerSchema()._default(0).minimum(BigDecimal.ZERO)))
                    .addParametersItem(new Parameter().name("size").in("query")
                            .description("Cantidad de personas por pagina")
                            .schema(new IntegerSchema()._default(20).minimum(BigDecimal.ONE)
                                    .maximum(BigDecimal.valueOf(100))))
                    .addParametersItem(new Parameter().name("X-Role").in("header").required(true)
                            .description("Unico valor admitido: ADMIN. Cabecera simulada, no autenticada.")
                            .schema(new StringSchema()._enum(List.of("ADMIN"))))
                    .responses(new ApiResponses()
                            .addApiResponse(OK, response("Pagina de personas", "PersonasPageResponse"))
                            .addApiResponse(BAD_REQUEST, response("Parametros invalidos", API_RESPONSE_SCHEMA))
                            .addApiResponse("403", response("Rol no autorizado o cabecera ausente", API_RESPONSE_SCHEMA))
                            .addApiResponse(INTERNAL_SERVER_ERROR, response(ERROR_INTERNO, API_RESPONSE_SCHEMA)));
            openApi.path(PersonaPaths.PERSONAS, new PathItem().post(register).get(list));
            Operation enroll = new Operation()
                    .operationId("inscribirPersonaEnBootcamps")
                    .tags(List.of(PERSONAS_TAG))
                    .summary("Inscribir una persona en uno o varios bootcamps")
                    .description("Operacion publica sin autenticacion. Todo o nada: si un bootcamp falla no se guarda ninguno. "
                            + "Maximo 5 bootcamps activos (en curso o futuros) por persona. Cada bootcamp ocurre cada dia "
                            + "entre fechaLanzamiento y fechaFin (fechaLanzamiento + duracionDias - 1) de horaInicio a horaFin, "
                            + "hora de America/Bogota. Dos bootcamps se solapan si comparten dias y sus horarios se cruzan; "
                            + "que uno termine justo cuando empieza el otro es valido. Consulta los bootcamps a ms-bootcamp.")
                    .addParametersItem(new Parameter().name("personaId").in("path").required(true)
                            .description("Identificador entero positivo de 64 bits de la persona")
                            .schema(new IntegerSchema().format("int64").minimum(BigDecimal.ONE)))
                    .requestBody(new RequestBody().required(true)
                            .content(json(new Schema<>().$ref("#/components/schemas/InscribirPersonaRequest"))))
                    .responses(new ApiResponses()
                            .addApiResponse("201", response("Inscripciones creadas", "InscripcionesResponse"))
                            .addApiResponse(BAD_REQUEST, response("Persona o solicitud invalida", API_RESPONSE_SCHEMA))
                            .addApiResponse("404", response("Persona o bootcamp no encontrado", API_RESPONSE_SCHEMA))
                            .addApiResponse("409", response("Inscripcion repetida, solapada, limite de 5 o bootcamp finalizado",
                                    API_RESPONSE_SCHEMA))
                            .addApiResponse(INTERNAL_SERVER_ERROR, response(ERROR_INTERNO, API_RESPONSE_SCHEMA))
                            .addApiResponse("503", response("ms-bootcamp no disponible", API_RESPONSE_SCHEMA)));
            openApi.path(PersonaPaths.INSCRIPCIONES_POR_PERSONA, new PathItem().post(enroll));
        };
    }

    private ApiResponse response(String description, String schemaName) {
        return new ApiResponse().description(description)
                .content(json(new Schema<>().$ref("#/components/schemas/" + schemaName)));
    }

    private Content json(Schema<?> schema) {
        return new Content().addMediaType(org.springframework.http.MediaType.APPLICATION_JSON_VALUE,
                new MediaType().schema(schema));
    }
}
