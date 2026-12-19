package org.sopt.makers.api.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.ComposedSchema;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import java.util.Set;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

  private static final String BEARER_AUTH = "bearerAuth";

  @Bean
  public OpenAPI openAPI() {
    return new OpenAPI()
        .addServersItem(new Server().url("/"))
        .info(new Info().title("SOPT Makers API").version("v1"))
        .addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH))
        .components(
            new Components()
                .addSecuritySchemes(
                    BEARER_AUTH,
                    new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")));
  }

  @Bean
  public GroupedOpenApi adminApi() {
    return GroupedOpenApi.builder()
        .group("Admin")
        .packagesToScan("org.sopt.makers.api.controller.admin")
        .build();
  }

  @Bean
  public GroupedOpenApi appApi() {
    return GroupedOpenApi.builder()
        .group("App")
        .packagesToScan("org.sopt.makers.api.controller.app")
        .build();
  }

  @Bean
  public GroupedOpenApi authApi() {
    return GroupedOpenApi.builder()
        .group("Auth")
        .packagesToScan("org.sopt.makers.api.controller.auth")
        .build();
  }

  @Bean
  public GroupedOpenApi crewApi() {
    return GroupedOpenApi.builder()
        .group("Crew")
        .addOpenApiCustomizer(this::crewResponseSchemas)
        .packagesToScan("org.sopt.makers.api.controller.crew")
        .build();
  }

  @Bean
  public GroupedOpenApi officialApi() {
    return GroupedOpenApi.builder()
        .group("Official")
        .packagesToScan(
            "org.sopt.makers.api.controller.official", "org.sopt.makers.api.controller.internal")
        .build();
  }

  @Bean
  public GroupedOpenApi userApi() {
    return GroupedOpenApi.builder()
        .group("User")
        .packagesToScan("org.sopt.makers.api.controller.user")
        .build();
  }

  private void crewResponseSchemas(OpenAPI api) {
    api.getPaths()
        .values()
        .forEach(
            path ->
                path.readOperations()
                    .forEach(
                        operation ->
                            operation
                                .getResponses()
                                .values()
                                .forEach(
                                    response -> {
                                      var content = response.getContent();
                                      if (content != null && content.containsKey("*/*"))
                                        content.put("application/json", content.remove("*/*"));
                                    })));
    var schemas = api.getComponents().getSchemas();
    var empty = schemas.get("BaseResponseVoid");
    if (empty != null) {
      var nullData = new Schema<>();
      nullData.setTypes(Set.of("null"));
      empty.addProperty("data", nullData);
    }
    schemas.forEach(
        (name, schema) -> {
          if (name.startsWith("BaseResponse")
              && schema.getProperties() != null
              && schema.getProperties().containsKey("data")) {
            Schema<?> wrapper = schema;
            wrapper.setRequired(List.of("success", "message", "data"));
          }
        });
    var property = schemas.get("BaseResponseObject");
    if (property != null) {
      var value = new ObjectSchema().additionalProperties(true);
      property.addProperty(
          "data",
          new ComposedSchema().addOneOfItem(value).addOneOfItem(new ArraySchema().items(value)));
    }
  }
}
