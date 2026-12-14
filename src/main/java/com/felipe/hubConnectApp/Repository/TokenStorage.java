package com.felipe.hubConnectApp.Repository;

import org.springframework.stereotype.Component;

/** Guarda em memória os tokens OAuth do HubSpot; eles se perdem quando a aplicação é reiniciada. */
@Component
public class TokenStorage {

	/** Margem para considerar o token expirado antes do prazo real **/
	private static final long MARGEM_EXPIRACAO_MS = 60_000L;

	private String accessToken;
	private String refreshToken;
	private long tokenHoraExpiracao;

	/** Salva os tokens; mantém o refresh token anterior quando o HubSpot não envia um novo. */
	public synchronized void salvarTokens(String acesso, String refresh, int expiraSegundos) {
		this.accessToken = acesso;
		if (refresh != null && !refresh.isBlank()) {
			this.refreshToken = refresh;
		}
		this.tokenHoraExpiracao = System.currentTimeMillis() + (expiraSegundos * 1000L);
	}

	public synchronized void limpar() {
		this.accessToken = null;
		this.refreshToken = null;
		this.tokenHoraExpiracao = 0;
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

	/** Considera o token expirado um pouco antes do prazo, para não usar um token prestes a vencer. */
	public synchronized boolean isTokenExpirado() {
		return accessToken == null || System.currentTimeMillis() >= tokenHoraExpiracao - MARGEM_EXPIRACAO_MS;
	}
}
