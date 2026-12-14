package com.felipe.hubConnectApp.Config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

/** Metadados da documentação OpenAPI exibidos no Swagger UI. */
@Configuration
public class OpenApiConfig {

	@Bean
	public OpenAPI hubConnectOpenApi() {
		return new OpenAPI().info(new Info()
				.title("HubConnectApp API")
				.version("0.0.1")
				.description("API REST de integração com o HubSpot: autenticação OAuth 2.0, "
						+ "criação de contatos no CRM e recebimento de webhooks.\n\n"
						+ "Antes de criar contatos, autentique-se abrindo `GET /auth/login` diretamente no navegador."));
	}
}
