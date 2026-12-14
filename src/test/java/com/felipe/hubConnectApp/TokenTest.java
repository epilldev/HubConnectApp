package com.felipe.hubConnectApp;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.felipe.hubConnectApp.Repository.TokenStorage;

/** Testa as regras de expiração e armazenamento do TokenStorage. */
class TokenTest {

	@Test
	void tokenExpiraNoPrazoCorreto() {
		TokenStorage storage = new TokenStorage();
		assertThat(storage.isTokenExpirado()).isTrue();

		storage.salvarTokens("acesso", "refresh", 1800);
		assertThat(storage.isTokenExpirado()).isFalse();

		storage.salvarTokens("acesso", null, 0);
		assertThat(storage.isTokenExpirado()).isTrue();
		assertThat(storage.getRefreshToken()).isEqualTo("refresh");
	}

	@Test
	void limparRemoveOsTokens() {
		TokenStorage storage = new TokenStorage();
		storage.salvarTokens("acesso", "refresh", 1800);

		storage.limpar();

		assertThat(storage.possuiToken()).isFalse();
		assertThat(storage.getRefreshToken()).isNull();
	}
}
