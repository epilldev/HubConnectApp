package com.felipe.hubConnectApp;

import static org.springframework.test.web.client.ExpectedCount.times;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.client.RestTemplate;

import com.felipe.hubConnectApp.Repository.TokenStorage;

/** Testa a criação de contatos: validação, retry no rate limit e renovação do token. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ContatoControllerTest {

	private static final String CONTATOS_URL = "https://api.hubapi.com/crm/v3/objects/contacts";
	private static final String TOKEN_URL = "https://api.hubapi.com/oauth/v1/token";
	private static final String CONTATO_JSON = "{\"firstname\":\"Ana\",\"email\":\"ana@example.com\"}";
	private static final String CONTATO_CRIADO = "{\"id\":\"1\"}";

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

	/** Envia o JSON informado para POST /contatos/criar. */
	private ResultActions criarContato(String json) throws Exception {
		return mockMvc.perform(post("/contatos/criar").contentType(MediaType.APPLICATION_JSON).content(json));
	}

	/** Sem autorização OAuth, a criação é recusada com 401 sem chamar o HubSpot. */
	@Test
	void semAutenticacaoRetorna401() throws Exception {
		criarContato(CONTATO_JSON).andExpect(status().isUnauthorized());
		hubspot.verify();
	}

	/** Contato sem nenhum campo preenchido é recusado com 400 antes de chamar o HubSpot. */
	@Test
	void semCamposRetorna400() throws Exception {
		criarContato("{}").andExpect(status().isBadRequest());
		hubspot.verify();
	}

	/** Cria o contato enviando o token no header Authorization e apenas os campos preenchidos. */
	@Test
	void criaContatoEnviandoSoCamposPreenchidos() throws Exception {
		tokenStorage.salvarTokens("token", "refresh", 1800);
		hubspot.expect(requestTo(CONTATOS_URL))
				.andExpect(method(HttpMethod.POST))
				.andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer token"))
				.andExpect(jsonPath("$.properties.email").value("ana@example.com"))
				.andExpect(jsonPath("$.properties.phone").doesNotExist())
				.andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body(CONTATO_CRIADO));

		criarContato(CONTATO_JSON).andExpect(status().isCreated());
		hubspot.verify();
	}

	/** Após um 429 do HubSpot, a chamada é repetida e o contato é criado. */
	@Test
	void rateLimitRefazAChamadaEConcluiComSucesso() throws Exception {
		tokenStorage.salvarTokens("token", "refresh", 1800);
		hubspot.expect(requestTo(CONTATOS_URL))
				.andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS).header(HttpHeaders.RETRY_AFTER, "1"));
		hubspot.expect(requestTo(CONTATOS_URL))
				.andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body(CONTATO_CRIADO));

		criarContato(CONTATO_JSON).andExpect(status().isCreated());
		hubspot.verify();
	}

	/** Se o 429 persistir, faz as 3 tentativas e devolve 429 com o Retry-After do HubSpot. */
	@Test
	void rateLimitPersistenteDevolve429AposTodasAsTentativas() throws Exception {
		tokenStorage.salvarTokens("token", "refresh", 1800);
		hubspot.expect(times(3), requestTo(CONTATOS_URL))
				.andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS).header(HttpHeaders.RETRY_AFTER, "10"));

		criarContato(CONTATO_JSON)
				.andExpect(status().isTooManyRequests())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
						.string(HttpHeaders.RETRY_AFTER, "10"));
		hubspot.verify();
	}

	/** Token expirado é renovado com o refresh token antes de criar o contato. */
	@Test
	void tokenExpiradoERenovadoAntesDaChamada() throws Exception {
		tokenStorage.salvarTokens("velho", "refresh", 0);
		hubspot.expect(requestTo(TOKEN_URL))
				.andExpect(content().formDataContains(Map.of("grant_type", "refresh_token", "refresh_token", "refresh")))
				.andRespond(withSuccess("{\"access_token\":\"novo\",\"expires_in\":1800}", MediaType.APPLICATION_JSON));
		hubspot.expect(requestTo(CONTATOS_URL))
				.andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer novo"))
				.andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body(CONTATO_CRIADO));

		criarContato(CONTATO_JSON).andExpect(status().isCreated());
		hubspot.verify();
	}

	/** Token rejeitado pelo HubSpot (401) é renovado e a chamada repetida com o novo token. */
	@Test
	void tokenRejeitadoPeloHubSpotERenovadoERepetido() throws Exception {
		tokenStorage.salvarTokens("revogado", "refresh", 1800);
		hubspot.expect(requestTo(CONTATOS_URL))
				.andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer revogado"))
				.andRespond(withStatus(HttpStatus.UNAUTHORIZED));
		hubspot.expect(requestTo(TOKEN_URL))
				.andRespond(withSuccess("{\"access_token\":\"novo\",\"expires_in\":1800}", MediaType.APPLICATION_JSON));
		hubspot.expect(requestTo(CONTATOS_URL))
				.andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer novo"))
				.andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body(CONTATO_CRIADO));

		criarContato(CONTATO_JSON).andExpect(status().isCreated());
		hubspot.verify();
	}

	/** Se a renovação do token falhar, responde 401 pedindo nova autenticação. */
	@Test
	void falhaNaRenovacaoRetorna401() throws Exception {
		tokenStorage.salvarTokens("velho", "refresh-invalido", 0);
		hubspot.expect(requestTo(TOKEN_URL)).andRespond(withStatus(HttpStatus.BAD_REQUEST));

		criarContato(CONTATO_JSON).andExpect(status().isUnauthorized());
		hubspot.verify();
	}

	/** Erros do HubSpot, como 409 (contato já existe), são repassados com o mesmo status. */
	@Test
	void conflitoDoHubSpotERepassado() throws Exception {
		tokenStorage.salvarTokens("token", "refresh", 1800);
		hubspot.expect(requestTo(CONTATOS_URL))
				.andRespond(withStatus(HttpStatus.CONFLICT).contentType(MediaType.APPLICATION_JSON)
						.body("{\"message\":\"Contact already exists\"}"));

		criarContato(CONTATO_JSON).andExpect(status().isConflict());
		hubspot.verify();
	}
}
