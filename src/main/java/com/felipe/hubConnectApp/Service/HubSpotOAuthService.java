package com.felipe.hubConnectApp.Service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import com.fasterxml.jackson.databind.JsonNode;
import com.felipe.hubConnectApp.Repository.TokenStorage;

@Service
public class HubSpotOAuthService {

	private static final Logger logger = LoggerFactory.getLogger(HubSpotOAuthService.class);

	private final TokenStorage tokenStorage;
	private final RestTemplate restTemplate = new RestTemplate();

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

	public HubSpotOAuthService(TokenStorage tokenStorage) {
		this.tokenStorage = tokenStorage;
	}

	/** Monta a URL de autorização com os parâmetros devidamente codificados **/
	public String montarUrlAutorizacao() {
		return UriComponentsBuilder.fromUriString(authUrl)
				.queryParam("client_id", clientId)
				.queryParam("redirect_uri", redirectUri)
				.queryParam("scope", scope)
				.encode()
				.toUriString();
	}

	/** Troca o código de autorização por tokens e os armazena **/
	public void trocarCodigoPorToken(String codigo) {
		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("grant_type", "authorization_code");
		form.add("client_id", clientId);
		form.add("client_secret", clientSecret);
		form.add("redirect_uri", redirectUri);
		form.add("code", codigo);

		solicitarToken(form);
		logger.info("Tokens do HubSpot obtidos com sucesso.");
	}

	/**
	 * Retorna um access token válido, renovando-o com o refresh token quando
	 * estiver expirado.
	 *
	 * @throws IllegalStateException se a aplicação ainda não foi autorizada
	 **/
	public String obterTokenValido() {
		if (!tokenStorage.possuiToken()) {
			throw new IllegalStateException("Aplicação não autorizada. Acesse /auth/url para autenticar.");
		}
		if (tokenStorage.isTokenExpirado()) {
			renovarToken();
		}
		return tokenStorage.getAccessToken();
	}

	private synchronized void renovarToken() {
		// Outra thread pode já ter renovado enquanto esta aguardava o lock
		if (!tokenStorage.isTokenExpirado()) {
			return;
		}
		String refreshToken = tokenStorage.getRefreshToken();
		if (refreshToken == null) {
			throw new IllegalStateException("Token expirado e sem refresh token. Acesse /auth/url para autenticar.");
		}

		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("grant_type", "refresh_token");
		form.add("client_id", clientId);
		form.add("client_secret", clientSecret);
		form.add("refresh_token", refreshToken);

		solicitarToken(form);
		logger.info("Access token do HubSpot renovado.");
	}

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
