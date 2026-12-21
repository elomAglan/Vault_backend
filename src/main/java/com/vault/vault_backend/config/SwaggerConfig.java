package com.vault.vault_backend.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Documentation OpenAPI, servie sur /swagger-ui.html. */
@Configuration
public class SwaggerConfig {

    public static final String BEARER = "bearerAuth";
    public static final String SECRET_KEY = "secretKey";

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("SecureVault API")
                        .description("""
                                Authentification clé en main pour développeurs.

                                - **/api/** : dashboard développeur, authentifié par `Bearer <accessToken>`.
                                - **/sdk/{publicKey}/** : inscription et connexion des utilisateurs finaux d'un projet.
                                - **/sdk/admin/** : administration d'un projet, authentifiée par l'en-tête `X-Secret-Key`.
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Elom AGLAN")
                                .url("https://github.com/elomAglan/Vault_backend"))
                        .license(new License()
                                .name("MIT")
                                .url("https://github.com/elomAglan/Vault_backend/blob/main/LICENSE")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER))
                .components(new Components()
                        .addSecuritySchemes(BEARER, new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT"))
                        .addSecuritySchemes(SECRET_KEY, new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .name("X-Secret-Key")));
    }
}
