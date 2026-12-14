package com.felipe.hubConnectApp.Repository;

import org.springframework.stereotype.Component;

/**
 * Armazena em memória os tokens OAuth do HubSpot. Os tokens se perdem quando a
 * aplicação é reiniciada.
 **/
@Component
public class TokenStorage {

	/** Margem para considerar o token expirado antes do prazo real **/
	private static final long MARGEM_EXPIRACAO_MS = 60_000L;

	private String accessToken;
	private String refreshToken;
	private long tokenHoraExpiracao;

	public synchronized void salvarTokens(String acesso, String refresh, int expiraSegundos) {
		this.accessToken = acesso;
		if (refresh != null && !refresh.isBlank()) {
			this.refreshToken = refresh;
		}
		this.tokenHoraExpiracao = System.currentTimeMillis() + (expiraSegundos * 1000L);
	}

	public synchronized String getAccessToken() {
		return accessToken;
	}

	public synchronized String getRefreshToken() {
		return refreshToken;
	}

	public synchronized boolean possuiToken() {
		return accessToken != null;
	}

	/** Considera expirado um pouco antes do prazo, para evitar requisições com token vencendo **/
	public synchronized boolean isTokenExpirado() {
		return accessToken == null || System.currentTimeMillis() >= tokenHoraExpiracao - MARGEM_EXPIRACAO_MS;
	}
}
