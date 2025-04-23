package com.felipe.hubConnectApp.Repository;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.felipe.hubConnectApp.Constants.HubOAuthConstantes;

public class TokenStorage {

	private static String accessToken;
	private static String refreshToken;
	private static int expiraSegundos;
	private static long tokenHoraExpiracao;

	/** Método para salvar o token em tempo de execução **/
	public static void salvarTokens(String acesso, String refresh, int expiraSegundos) {
		accessToken = acesso;
		refreshToken = refresh;
		TokenStorage.expiraSegundos = expiraSegundos;
		tokenHoraExpiracao = System.currentTimeMillis() + (expiraSegundos * 1000L);
		System.out.println("Tokens salvos com sucesso.");
	}

	public static String getAccessToken() {
		return accessToken;
	}

	public static String getRefreshToken() {
		return refreshToken;
	}

	public static boolean isTokenExpirado() {
		return System.currentTimeMillis() >= tokenHoraExpiracao;
	}

	/**
	 * Método para verificar se o token está expirado com base no tempo, evitar
	 * requisições desnecessárias
	 **/
	public static boolean tokenExpirado() {
		long tokenExpiracaoLimite = tokenHoraExpiracao + (expiraSegundos * 1000L);
		return System.currentTimeMillis() > tokenExpiracaoLimite;
	}

	/** Método que troca o código por token e retorna o token **/
	public static String trocarCodigoPorToken(String codigo, String clientId, String redirectUri) {

		ObjectMapper objectMapper = new ObjectMapper();
		String url = HubOAuthConstantes.TOKEN_URL;
		String clientSecret = HubOAuthConstantes.CLIENT_SECRET;

		MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
		map.add("grant_type", "authorization_code");
		map.add("client_id", clientId);
		map.add("client_secret", clientSecret);
		map.add("redirect_uri", redirectUri);
		map.add("code", codigo);

		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

		HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(map, headers);

		RestTemplate restTemplate = new RestTemplate();
		ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.POST, entity, String.class);

		try {
			JsonNode json = objectMapper.readTree(response.getBody());

			String accessToken = json.get("access_token").asText();
			String refreshToken = json.get("refresh_token").asText();
			int expiresIn = json.get("expires_in").asInt();

			TokenStorage.salvarTokens(accessToken, refreshToken, expiresIn);

			System.out.println("Access Token: " + TokenStorage.getAccessToken());
			System.out.println("Token Expirado? " + TokenStorage.tokenExpirado());

			return accessToken;

		} catch (Exception e) {
			System.err.println("Erro ao processar a resposta: " + e.getMessage());
			return "Erro ao processar a resposta do HubSpot";
		}
	}
}
