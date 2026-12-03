package com.marketplace.backend.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String BEARER_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI marketplaceOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Marketplace API")
                        .version("1.0.0")
                        .description("REST API интернет-магазина: JWT auth, каталог с кэшем Redis, корзина и промокоды, MinIO для изображений."))
                .components(new Components().addSecuritySchemes(
                        BEARER_SCHEME,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("JWT access token. Пример: Bearer eyJhbGciOiJIUzI1NiJ9...")
                ));
    }

    @Bean
    public OpenApiCustomizer bearerSecurityCustomizer() {
        return openApi -> {
            if (openApi.getPaths() == null) {
                return;
            }
            openApi.getPaths().forEach((path, pathItem) ->
                    pathItem.readOperationsMap().forEach((method, operation) -> {
                        if (requiresJwt(path, method)) {
                            boolean alreadySet = operation.getSecurity() != null
                                    && operation.getSecurity().stream()
                                    .anyMatch(sec -> sec.containsKey(BEARER_SCHEME));
                            if (!alreadySet) {
                                operation.addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME));
                            }
                        }
                    })
            );
        };
    }

    private boolean requiresJwt(String path, PathItem.HttpMethod method) {
        if (path.startsWith("/api/auth/")) {
            return false;
        }
        return !(method == PathItem.HttpMethod.GET
                && (path.equals("/api/products") || path.equals("/api/products/{id}")));
    }
}
