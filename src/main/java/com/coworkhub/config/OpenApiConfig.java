package com.coworkhub.config;

import com.coworkhub.presentation.dto.response.ErrorResponse;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.LinkedHashMap;
import java.util.Map;

@Configuration
public class OpenApiConfig {

    public static final String BEARER_AUTH = "bearerAuth";

    @Bean
    public OpenAPI coworkHubOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("CoWorkHub API")
                        .version("1.0")
                        .description("API REST para gestionar una red de coworking: sedes, salas, equipamiento, "
                                + "servicios adicionales, planes, miembros y reservas.")
                        .contact(new Contact().name("Felipe Rojas").url("https://github.com/feli-droid/coworkhub")))
                .components(new Components()
                        .addSecuritySchemes(BEARER_AUTH, new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Token obtenido en POST /auth/login. Pegar solo el token, sin 'Bearer'.")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH));
    }

    /** Agrega las respuestas de error (cuerpo único) a todos los endpoints. */
    @Bean
    public OpenApiCustomizer errorResponsesCustomizer() {
        return openApi -> {
            if (openApi.getComponents() == null) {
                openApi.setComponents(new Components());
            }
            ModelConverters.getInstance().read(ErrorResponse.class)
                    .forEach((name, schema) -> openApi.getComponents().addSchemas(name, schema));

            if (openApi.getPaths() == null) {
                return;
            }
            openApi.getPaths().forEach((path, item) -> item.readOperationsMap().forEach((method, operation) -> {
                ApiResponses responses = operation.getResponses();
                boolean writes = method != PathItem.HttpMethod.GET;

                responses.putIfAbsent("400", error("Datos faltantes o con formato inválido",
                        "Datos inválidos - nombre: El nombre es obligatorio", "VALIDACION"));
                responses.putIfAbsent("401", error("Sin token, o con un token alterado o vencido",
                        "Token ausente, inválido o vencido", "NO_AUTENTICADO"));
                responses.putIfAbsent("403", error("El usuario no tiene permiso",
                        "No tiene permiso para realizar esta acción", "ACCESO_DENEGADO"));
                if (path.contains("{")) {
                    responses.putIfAbsent("404", error("El recurso no existe",
                            "No existe Sala con id 99", "NO_ENCONTRADO"));
                }
                if (writes) {
                    responses.putIfAbsent("409", error("Se viola una regla de negocio o hay un duplicado",
                            "La sala ya está reservada en ese horario", "RN-01"));
                }
                responses.putIfAbsent("500", error("Error inesperado del servidor",
                        "Ocurrió un error inesperado en el servidor", "ERROR_INTERNO"));
            }));
        };
    }

    private static ApiResponse error(String description, String message, String code) {
        Map<String, Object> example = new LinkedHashMap<>();
        example.put("error", message);
        example.put("codigo", code);
        example.put("timestamp", "2026-12-15T13:00:00Z");

        return new ApiResponse()
                .description(description)
                .content(new Content().addMediaType("application/json", new MediaType()
                        .schema(new Schema<>().$ref("#/components/schemas/ErrorResponse"))
                        .example(example)));
    }
}