package com.felipe.hubConnectApp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** Testa se a especificação OpenAPI e o Swagger UI estão acessíveis e completos. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DocumentacaoApiTest {

	@Autowired
	private MockMvc mockMvc;

	/** A especificação OpenAPI deve listar todos os endpoints da API. */
	@Test
	void documentacaoOpenApiDescreveOsEndpoints() throws Exception {
		String docs = mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andReturn().getResponse()
				.getContentAsString();

		assertThat(docs).contains("HubConnectApp API", "/auth/login", "/auth/url", "/auth/callback",
				"/contatos/criar", "/webhook/contato");
	}

	/** O Swagger UI deve abrir sem autenticação. */
	@Test
	void swaggerUiEstaAcessivel() throws Exception {
		mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
	}
}
