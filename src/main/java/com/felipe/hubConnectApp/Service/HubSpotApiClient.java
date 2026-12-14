package com.felipe.hubConnectApp.Service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

import com.felipe.hubConnectApp.Exception.HubSpotApiException;

/** Cliente da API do HubSpot: autentica as chamadas, renova o token após 401 e refaz a chamada após 429. */
@Component
public class HubSpotApiClient {

	private static final Logger logger = LoggerFactory.getLogger(HubSpotApiClient.class);

	private final RestTemplate restTemplate;
	private final HubSpotOAuthService oauthService;

	@Value("${hubspot.api.url}")
	private String apiUrl;

	@Value("${hubspot.api.retry.max-tentativas:3}")
	private int maxTentativas;

	@Value("${hubspot.api.retry.espera-inicial-ms:1000}")
	private long esperaInicialMs;

	@Value("${hubspot.api.retry.espera-maxima-ms:10000}")
	private long esperaMaximaMs;

	public HubSpotApiClient(RestTemplate restTemplate, HubSpotOAuthService oauthService) {
		this.restTemplate = restTemplate;
		this.oauthService = oauthService;
	}

	/** POST autenticado: renova o token uma vez após 401 e tenta de novo após 429 até o limite de tentativas. */
	public ResponseEntity<String> post(String caminho, Object corpo) {
		String url = apiUrl + caminho;
		String token = oauthService.obterTokenValido();
		boolean tokenJaRenovado = false;
		int tentativa = 1;

		while (true) {
			try {
				return restTemplate.exchange(url, HttpMethod.POST, new HttpEntity<>(corpo, montarHeaders(token)),
						String.class);
			} catch (HttpStatusCodeException e) {
				int status = e.getStatusCode().value();

				if (status == HttpStatus.UNAUTHORIZED.value() && !tokenJaRenovado) {
					logger.info("HubSpot rejeitou o token; renovando e repetindo a chamada.");
					token = oauthService.renovarAposRejeicao(token);
					tokenJaRenovado = true;
				} else if (status == HttpStatus.TOO_MANY_REQUESTS.value() && tentativa < maxTentativas) {
					long espera = calcularEspera(e, tentativa);
					logger.warn("Rate limit do HubSpot (tentativa {}/{}); nova tentativa em {} ms.", tentativa,
							maxTentativas, espera);
					aguardar(espera);
					tentativa++;
				} else {
					throw HubSpotApiException.de(e);
				}
			}
		}
	}

	private HttpHeaders montarHeaders(String token) {
		HttpHeaders headers = new HttpHeaders();
		headers.setBearerAuth(token);
		headers.setContentType(MediaType.APPLICATION_JSON);
		return headers;
	}

	/** Usa o Retry-After do HubSpot quando houver; senão, backoff exponencial (inicial × 2^(tentativa-1)), até o máximo. */
	private long calcularEspera(HttpStatusCodeException e, int tentativa) {
		long espera = esperaInicialMs * (1L << (tentativa - 1));

		HttpHeaders headers = e.getResponseHeaders();
		String retryAfter = headers != null ? headers.getFirst(HttpHeaders.RETRY_AFTER) : null;
		if (retryAfter != null) {
			try {
				espera = Long.parseLong(retryAfter.trim()) * 1000L;
			} catch (NumberFormatException formatoNaoNumerico) {
				// Retry-After em formato de data: mantém o backoff exponencial
			}
		}
		return Math.min(espera, esperaMaximaMs);
	}

	private void aguardar(long milissegundos) {
		try {
			Thread.sleep(milissegundos);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new HubSpotApiException(HttpStatus.SERVICE_UNAVAILABLE, "Chamada ao HubSpot interrompida.", null);
		}
	}
}
