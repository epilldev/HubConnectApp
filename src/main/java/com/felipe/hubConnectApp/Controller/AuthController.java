package com.felipe.hubConnectApp.Controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.HttpStatusCodeException;

import com.felipe.hubConnectApp.Service.HubSpotOAuthService;

@RestController
@RequestMapping("/auth")
public class AuthController {

	private static final Logger logger = LoggerFactory.getLogger(AuthController.class);

	private final HubSpotOAuthService oauthService;

	public AuthController(HubSpotOAuthService oauthService) {
		this.oauthService = oauthService;
	}

	/** ENDPOINT: Geração da Authorization URL **/
	@GetMapping("/url")
	public String getAuthUrl() {
		return oauthService.montarUrlAutorizacao();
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

		try {
			oauthService.trocarCodigoPorToken(codigo);
			return ResponseEntity.ok("Autenticação concluída. A aplicação já pode criar contatos no HubSpot.");
		} catch (HttpStatusCodeException e) {
			logger.error("HubSpot recusou a troca do código: {} {}", e.getStatusCode(), e.getResponseBodyAsString());
			return ResponseEntity.status(e.getStatusCode())
					.body("Erro ao trocar o código por token: " + e.getResponseBodyAsString());
		} catch (Exception e) {
			logger.error("Erro ao trocar o código por token", e);
			return ResponseEntity.status(500).body("Erro ao trocar o código por token: " + e.getMessage());
		}
	}

}
