package com.felipe.hubConnectApp.Controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.felipe.hubConnectApp.Repository.TokenStorage;

import lombok.Getter;

@RestController
@Getter
@RequestMapping("/auth")
public class AuthController {

	@Value("${hubspot.auth.url}")
	private String authUrl;

	@Value("${hubspot.client.id}")
	private String clientId;

	@Value("${hubspot.redirect.uri}")
	private String redirectUri;

	@Value("${hubspot.scope}")
	private String scope;

	/** ENDPOINT: Geração da Authorization URL **/
	@GetMapping("/url")
	public String getAuthUrl() {

		String urlAutenticacaoComParametros = String.format("%s?client_id=%s&redirect_uri=%s&scope=%s", authUrl,
				clientId, redirectUri, scope);

		return urlAutenticacaoComParametros;
	}

	/** ENDPOINT: Processamento do Callback OAuth **/
	@GetMapping("/callback")
	public ResponseEntity<String> tratarRetornoAutenticacao(
			@RequestParam(name = "code", required = false) String codigo,
			@RequestParam(name = "error", required = false) String erro) {

		if (erro != null) {
			return ResponseEntity.badRequest().body("Erro ao autenticar: " + erro);
		}

		if (codigo == null || codigo.isBlank()) {
			return ResponseEntity.badRequest().body("Código de autorização ausente ou inválido.");
		}

		System.out.println("Código de autorização recebido: " + codigo);

		try {
			String resposta = TokenStorage.trocarCodigoPorToken(codigo, this.clientId, this.redirectUri);
			return ResponseEntity.ok(resposta);
		} catch (Exception e) {
			e.printStackTrace();
			return ResponseEntity.status(500).body("Erro ao trocar o código por token: " + e.getMessage());
		}
	}

}
