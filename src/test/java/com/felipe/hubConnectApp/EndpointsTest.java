package com.felipe.hubConnectApp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.felipe.hubConnectApp.Repository.TokenStorage;

@SpringBootTest(properties = { "hubspot.client.id=meu-client-id", "hubspot.client.secret=segredo" })
@AutoConfigureMockMvc
class EndpointsTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void urlDeAutorizacaoCodificaParametros() throws Exception {
		String url = mockMvc.perform(get("/auth/url")).andExpect(status().isOk()).andReturn().getResponse()
				.getContentAsString();

		assertThat(url).startsWith("https://app.hubspot.com/oauth/authorize?client_id=meu-client-id")
				.contains("redirect_uri=http://localhost:8080/auth/callback")
				.contains("scope=crm.objects.contacts.read%20crm.objects.contacts.write");
	}

	@Test
	void criarContatoSemAutenticacaoRetorna401() throws Exception {
		mockMvc.perform(post("/contatos/criar").contentType(MediaType.APPLICATION_JSON)
				.content("{\"firstname\":\"Ana\",\"email\":\"ana@example.com\"}"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void criarContatoSemCamposRetorna400() throws Exception {
		mockMvc.perform(post("/contatos/criar").contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void webhookAceitaArrayDeEventos() throws Exception {
		mockMvc.perform(post("/webhook/contato").contentType(MediaType.APPLICATION_JSON)
				.content("[{\"subscriptionType\":\"contact.creation\",\"objectId\":123,\"eventId\":1}]"))
				.andExpect(status().isOk());
	}

	@Test
	void webhookAceitaObjetoDeFluxoDeTrabalho() throws Exception {
		mockMvc.perform(post("/webhook/contato").contentType(MediaType.APPLICATION_JSON)
				.content("{\"hs_object_id\":123,\"email\":\"ana@example.com\"}"))
				.andExpect(status().isOk());
	}

	@Test
	void webhookVazioRetorna400() throws Exception {
		mockMvc.perform(post("/webhook/contato").contentType(MediaType.APPLICATION_JSON).content("[]"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void documentacaoOpenApiDescreveOsEndpoints() throws Exception {
		String docs = mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andReturn().getResponse()
				.getContentAsString();

		assertThat(docs).contains("HubConnectApp API", "/auth/url", "/auth/callback", "/contatos/criar",
				"/webhook/contato");
	}

	@Test
	void swaggerUiEstaAcessivel() throws Exception {
		mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
	}

	@Test
	void tokenExpiraNoPrazoCorreto() {
		TokenStorage storage = new TokenStorage();
		assertThat(storage.isTokenExpirado()).isTrue();

		storage.salvarTokens("acesso", "refresh", 1800);
		assertThat(storage.isTokenExpirado()).isFalse();

		storage.salvarTokens("acesso", null, 0);
		assertThat(storage.isTokenExpirado()).isTrue();
		assertThat(storage.getRefreshToken()).isEqualTo("refresh");
	}
}
