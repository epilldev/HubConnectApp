package com.felipe.hubConnectApp.Exception;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.HttpStatusCodeException;

/** Erro devolvido pela API do HubSpot, repassado ao cliente com o mesmo status, corpo e Retry-After. */
public class HubSpotApiException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	private final HttpStatusCode status;
	private final String corpo;
	private final String retryAfter;

	public HubSpotApiException(HttpStatusCode status, String corpo, String retryAfter) {
		super("HubSpot respondeu com status " + status.value());
		this.status = status;
		this.corpo = corpo;
		this.retryAfter = retryAfter;
	}

	public static HubSpotApiException de(HttpStatusCodeException e) {
		HttpHeaders headers = e.getResponseHeaders();
		String retryAfter = headers != null ? headers.getFirst(HttpHeaders.RETRY_AFTER) : null;
		return new HubSpotApiException(e.getStatusCode(), e.getResponseBodyAsString(), retryAfter);
	}

	public HttpStatusCode getStatus() {
		return status;
	}

	public String getCorpo() {
		return corpo;
	}

	public String getRetryAfter() {
		return retryAfter;
	}
}
