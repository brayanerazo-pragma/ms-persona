package com.example.resilient_api.infrastructure.entrypoints.config;

import com.example.resilient_api.infrastructure.entrypoints.dto.PersonaResponse;
import com.example.resilient_api.infrastructure.entrypoints.dto.RegistrarPersonaRequest;
import com.example.resilient_api.infrastructure.entrypoints.util.APIResponse;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class PersonaOpenApiConfig {
    @Bean
    public OpenApiCustomizer personaOpenApi() {
        return openApi -> {
            if (openApi.getComponents() == null) {
                openApi.setComponents(new Components());
            }
            ModelConverters converters = ModelConverters.getInstance();
            for (Class<?> type : List.of(RegistrarPersonaRequest.class, PersonaResponse.class, APIResponse.class)) {
                converters.readAll(type).forEach(openApi.getComponents()::addSchemas);
            }
            Operation register = new Operation()
                    .operationId("registrarPersona")
                    .tags(List.of("Personas"))
                    .summary("Registrar una persona")
                    .description("Operacion publica sin autenticacion. Nombre y correo se recortan; "
                            + "el correo es unico distinguiendo mayusculas y solo se valida su formato.")
                    .requestBody(new RequestBody().required(true)
                            .content(json(new Schema<>().$ref("#/components/schemas/RegistrarPersonaRequest"))))
                    .responses(new ApiResponses()
                            .addApiResponse("201", response("Persona registrada", "PersonaResponse"))
                            .addApiResponse("400", response("Solicitud invalida", "APIResponse"))
                            .addApiResponse("409", response("Correo duplicado", "APIResponse"))
                            .addApiResponse("500", response("Error interno", "APIResponse")));
            openApi.path("/personas", new PathItem().post(register));
            Operation consult = new Operation()
                    .operationId("consultarPersonaPorId")
                    .tags(List.of("Personas"))
                    .summary("Consultar una persona por ID")
                    .description("Operacion publica sin autenticacion; expone nombre y correo de la persona.")
                    .addParametersItem(new Parameter().name("id").in("path").required(true)
                            .description("Identificador entero positivo de 64 bits")
                            .schema(new IntegerSchema().format("int64").minimum(java.math.BigDecimal.ONE)))
                    .responses(new ApiResponses()
                            .addApiResponse("200", response("Persona encontrada", "PersonaResponse"))
                            .addApiResponse("400", response("Identificador invalido", "APIResponse"))
                            .addApiResponse("404", response("Persona no encontrada", "APIResponse"))
                            .addApiResponse("500", response("Error interno", "APIResponse")));
            openApi.path("/personas/{id}", new PathItem().get(consult));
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
