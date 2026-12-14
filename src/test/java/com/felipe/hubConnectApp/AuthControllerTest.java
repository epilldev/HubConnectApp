package com.felipe.hubConnectApp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.client.RestTemplate;

import com.felipe.hubConnectApp.Repository.TokenStorage;

import jakarta.servlet.http.Cookie;

/** Testa o fluxo OAuth: emissão e validação do state e troca do código por token. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerTest {

	private static final String COOKIE_STATE = "hubspot_oauth_state";
	private static final String TOKEN_URL = "https://api.hubapi.com/oauth/v1/token";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private RestTemplate restTemplate;

	@Autowired
	private TokenStorage tokenStorage;

	private MockRestServiceServer hubspot;

	/** Recria o HubSpot simulado e limpa os tokens, pois o contexto do Spring é compartilhado entre os testes. */
	@BeforeEach
	void preparar() {
		hubspot = MockRestServiceServer.bindTo(restTemplate).build();
		tokenStorage.limpar();
	}

	/** A URL de autorização deve levar o mesmo state gravado no cookie HttpOnly. */
	@Test
	void urlDeAutorizacaoTrazStateIgualAoCookie() throws Exception {
		MvcResult resultado = mockMvc.perform(get("/auth/url"))
				.andExpect(status().isOk())
				.andExpect(cookie().httpOnly(COOKIE_STATE, true))
				.andReturn();

		String state = resultado.getResponse().getCookie(COOKIE_STATE).getValue();
		assertThat(state).hasSizeGreaterThanOrEqualTo(43);
		assertThat(resultado.getResponse().getContentAsString())
				.startsWith("https://app.hubspot.com/oauth/authorize?client_id=meu-client-id")
				.contains("redirect_uri=http://localhost:8080/auth/callback")
				.contains("scope=crm.objects.contacts.read%20crm.objects.contacts.write")
				.contains("state=" + state);
	}

	/** Cada início de autenticação deve gerar um state novo, para não ser reaproveitado. */
	@Test
	void cadaChamadaGeraUmStateDiferente() throws Exception {
		String primeiro = mockMvc.perform(get("/auth/url")).andReturn().getResponse().getCookie(COOKIE_STATE).getValue();
		String segundo = mockMvc.perform(get("/auth/url")).andReturn().getResponse().getCookie(COOKIE_STATE).getValue();
		assertThat(primeiro).isNotEqualTo(segundo);
	}

	/** /auth/login deve redirecionar (302) ao HubSpot levando o state do cookie. */
	@Test
	void loginRedirecionaParaHubSpotComState() throws Exception {
		MvcResult resultado = mockMvc.perform(get("/auth/login"))
				.andExpect(status().isFound())
				.andExpect(cookie().exists(COOKIE_STATE))
				.andReturn();

		String state = resultado.getResponse().getCookie(COOKIE_STATE).getValue();
		assertThat(resultado.getResponse().getHeader("Location"))
				.startsWith("https://app.hubspot.com/oauth/authorize")
				.contains("state=" + state);
	}

	/** Callback sem state é recusado com 400 sem chamar o HubSpot. */
	@Test
	void callbackSemStateRetorna400() throws Exception {
		mockMvc.perform(get("/auth/callback").param("code", "codigo"))
				.andExpect(status().isBadRequest());
		hubspot.verify();
	}

	/** State forjado (diferente do cookie) é recusado, o cookie é apagado e nenhum token é salvo. */
	@Test
	void callbackComStateDiferenteDoCookieRetorna400() throws Exception {
		mockMvc.perform(get("/auth/callback").param("code", "codigo").param("state", "forjado")
				.cookie(new Cookie(COOKIE_STATE, "legitimo")))
				.andExpect(status().isBadRequest())
				.andExpect(cookie().maxAge(COOKIE_STATE, 0));
		hubspot.verify();
		assertThat(tokenStorage.possuiToken()).isFalse();
	}

	/** Com state válido, troca o código por tokens e apaga o cookie de uso único. */
	@Test
	void callbackValidoTrocaCodigoPorToken() throws Exception {
		hubspot.expect(requestTo(TOKEN_URL))
				.andExpect(method(HttpMethod.POST))
				.andExpect(content().formDataContains(Map.of("grant_type", "authorization_code", "code", "codigo",
						"client_secret", "segredo")))
				.andRespond(withSuccess("{\"access_token\":\"acesso\",\"refresh_token\":\"refresh\",\"expires_in\":1800}",
						MediaType.APPLICATION_JSON));

		mockMvc.perform(get("/auth/callback").param("code", "codigo").param("state", "abc")
				.cookie(new Cookie(COOKIE_STATE, "abc")))
				.andExpect(status().isOk())
				.andExpect(cookie().maxAge(COOKIE_STATE, 0));

		hubspot.verify();
		assertThat(tokenStorage.getAccessToken()).isEqualTo("acesso");
		assertThat(tokenStorage.getRefreshToken()).isEqualTo("refresh");
	}

	/** Se o HubSpot recusar o código, o erro é repassado e nenhum token é salvo. */
	@Test
	void callbackRepassaErroDoHubSpotNaTrocaDoCodigo() throws Exception {
		hubspot.expect(requestTo(TOKEN_URL))
				.andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON)
						.body("{\"status\":\"BAD_AUTH_CODE\"}"));

		mockMvc.perform(get("/auth/callback").param("code", "expirado").param("state", "abc")
				.cookie(new Cookie(COOKIE_STATE, "abc")))
				.andExpect(status().isBadRequest());

		assertThat(tokenStorage.possuiToken()).isFalse();
	}
}
