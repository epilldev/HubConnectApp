package com.felipe.hubConnectApp.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import com.fasterxml.jackson.databind.JsonNode;
import com.felipe.hubConnectApp.Exception.HubSpotApiException;
import com.felipe.hubConnectApp.Exception.NaoAutorizadoException;
import com.felipe.hubConnectApp.Repository.TokenStorage;

/** Fluxo OAuth 2.0 com o HubSpot: URL de autorização, state anti-CSRF, troca do código e renovação do token. */
@Service
public class HubSpotOAuthService {

	private static final Logger logger = LoggerFactory.getLogger(HubSpotOAuthService.class);
	private static final SecureRandom GERADOR_ALEATORIO = new SecureRandom();

	private final TokenStorage tokenStorage;
	private final RestTemplate restTemplate;

	@Value("${hubspot.auth.url}")
	private String authUrl;

	@Value("${hubspot.token.url}")
	private String tokenUrl;

	@Value("${hubspot.client.id}")
	private String clientId;

	@Value("${hubspot.client.secret}")
	private String clientSecret;

	@Value("${hubspot.redirect.uri}")
	private String redirectUri;

	@Value("${hubspot.scope}")
	private String scope;

	public HubSpotOAuthService(TokenStorage tokenStorage, RestTemplate restTemplate) {
		this.tokenStorage = tokenStorage;
		this.restTemplate = restTemplate;
	}

	/** Gera um state aleatório de 256 bits, imprevisível para um atacante. */
	public String gerarState() {
		byte[] bytes = new byte[32];
		GERADOR_ALEATORIO.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	/** Compara em tempo constante o state devolvido pelo HubSpot com o emitido para este navegador. */
	public boolean stateValido(String recebido, String esperado) {
		if (recebido == null || esperado == null || recebido.isBlank()) {
			return false;
		}
		return MessageDigest.isEqual(recebido.getBytes(StandardCharsets.UTF_8),
				esperado.getBytes(StandardCharsets.UTF_8));
	}

	public String montarUrlAutorizacao(String state) {
		return UriComponentsBuilder.fromUriString(authUrl)
				.queryParam("client_id", clientId)
				.queryParam("redirect_uri", redirectUri)
				.queryParam("scope", scope)
				.queryParam("state", state)
				.encode()
				.toUriString();
	}

	public void trocarCodigoPorToken(String codigo) {
		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("grant_type", "authorization_code");
		form.add("client_id", clientId);
		form.add("client_secret", clientSecret);
		form.add("redirect_uri", redirectUri);
		form.add("code", codigo);

		try {
			solicitarToken(form);
		} catch (HttpStatusCodeException e) {
			throw HubSpotApiException.de(e);
		}
		logger.info("Tokens do HubSpot obtidos com sucesso.");
	}

	/** Devolve um access token válido, renovando-o antes se estiver expirado. */
	public String obterTokenValido() {
		if (!tokenStorage.possuiToken()) {
			throw new NaoAutorizadoException("Aplicação não autorizada. Acesse /auth/login para autenticar.");
		}
		if (tokenStorage.isTokenExpirado()) {
			renovarSeExpirado();
		}
		return tokenStorage.getAccessToken();
	}

	/** Renova o token rejeitado pelo HubSpot (401), a menos que outra requisição já o tenha renovado. */
	public synchronized String renovarAposRejeicao(String tokenRejeitado) {
		if (Objects.equals(tokenStorage.getAccessToken(), tokenRejeitado)) {
			renovar();
		}
		return tokenStorage.getAccessToken();
	}

	/** Revalida dentro do lock porque outra thread pode ter renovado o token enquanto esta esperava. */
	private synchronized void renovarSeExpirado() {
		if (tokenStorage.isTokenExpirado()) {
			renovar();
		}
	}

	private void renovar() {
		String refreshToken = tokenStorage.getRefreshToken();
		if (refreshToken == null) {
			throw new NaoAutorizadoException("Token expirado e sem refresh token. Acesse /auth/login para autenticar novamente.");
		}

		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("grant_type", "refresh_token");
		form.add("client_id", clientId);
		form.add("client_secret", clientSecret);
		form.add("refresh_token", refreshToken);

		try {
			solicitarToken(form);
		} catch (HttpStatusCodeException e) {
			logger.warn("Falha ao renovar o token do HubSpot: {} {}", e.getStatusCode(), e.getResponseBodyAsString());
			throw new NaoAutorizadoException("Não foi possível renovar o token. Acesse /auth/login para autenticar novamente.");
		}
		logger.info("Access token do HubSpot renovado.");
	}

	/** Envia o formulário ao endpoint de token do HubSpot e guarda os tokens retornados. */
	private void solicitarToken(MultiValueMap<String, String> form) {
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

		JsonNode json = restTemplate.postForObject(tokenUrl, new HttpEntity<>(form, headers), JsonNode.class);

		if (json == null || !json.hasNonNull("access_token") || !json.hasNonNull("expires_in")) {
			throw new IllegalStateException("Resposta inválida do HubSpot ao obter token.");
		}

		String refresh = json.hasNonNull("refresh_token") ? json.get("refresh_token").asText() : null;
		tokenStorage.salvarTokens(json.get("access_token").asText(), refresh, json.get("expires_in").asInt());
	}
}
