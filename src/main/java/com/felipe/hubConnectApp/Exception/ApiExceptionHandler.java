package com.felipe.hubConnectApp.Exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Converte as exceções da aplicação em respostas HTTP, mantendo os controllers livres de try/catch. */
@RestControllerAdvice
public class ApiExceptionHandler {

	private static final Logger logger = LoggerFactory.getLogger(ApiExceptionHandler.class);

	@ExceptionHandler(RequisicaoInvalidaException.class)
	public ResponseEntity<String> requisicaoInvalida(RequisicaoInvalidaException e) {
		return ResponseEntity.badRequest().body(e.getMessage());
	}

	@ExceptionHandler(NaoAutorizadoException.class)
	public ResponseEntity<String> naoAutorizado(NaoAutorizadoException e) {
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
	}

	@ExceptionHandler(AssinaturaInvalidaException.class)
	public ResponseEntity<String> assinaturaInvalida(AssinaturaInvalidaException e) {
		logger.warn("Webhook recusado: {}", e.getMessage());
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
	}

	/** Repassa o erro do HubSpot; no rate limit esgotado, devolve 429 com o Retry-After como fallback ao cliente. */
	@ExceptionHandler(HubSpotApiException.class)
	public ResponseEntity<String> erroHubSpot(HubSpotApiException e) {
		if (e.getStatus().value() == HttpStatus.TOO_MANY_REQUESTS.value()) {
			ResponseEntity.BodyBuilder resposta = ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS);
			if (e.getRetryAfter() != null) {
				resposta.header(HttpHeaders.RETRY_AFTER, e.getRetryAfter());
			}
			return resposta.body("Rate limit do HubSpot atingido mesmo após novas tentativas. Tente novamente mais tarde.");
		}

		logger.warn("HubSpot respondeu {}: {}", e.getStatus().value(), e.getCorpo());
		ResponseEntity.BodyBuilder resposta = ResponseEntity.status(e.getStatus());
		if (e.getCorpo() != null && !e.getCorpo().isBlank()) {
			resposta.contentType(MediaType.APPLICATION_JSON);
		}
		return resposta.body(e.getCorpo());
	}
}
