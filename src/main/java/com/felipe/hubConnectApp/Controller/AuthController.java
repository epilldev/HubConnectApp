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

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/auth")
@Tag(name = "Autenticação", description = "Fluxo OAuth 2.0 (Authorization Code) com o HubSpot")
public class AuthController {

	private static final Logger logger = LoggerFactory.getLogger(AuthController.class);

	private final HubSpotOAuthService oauthService;

	public AuthController(HubSpotOAuthService oauthService) {
		this.oauthService = oauthService;
	}

	/** ENDPOINT: Geração da Authorization URL **/
	@Operation(summary = "Gera a URL de autorização", description = "Retorna a URL do HubSpot que deve ser aberta no navegador para autorizar a aplicação.")
	@ApiResponse(responseCode = "200", description = "URL de autorização")
	@GetMapping("/url")
	public String getAuthUrl() {
		return oauthService.montarUrlAutorizacao();
	}

	/** ENDPOINT: Processamento do Callback OAuth **/
	@Operation(summary = "Callback do OAuth", description = "Chamado pelo HubSpot após a autorização; troca o código recebido por access e refresh token. Não é chamado manualmente.")
	@ApiResponse(responseCode = "200", description = "Autenticação concluída")
	@ApiResponse(responseCode = "400", description = "Código ausente ou autorização negada")
	@ApiResponse(responseCode = "500", description = "Falha ao trocar o código por token")
	@GetMapping("/callback")
	public ResponseEntity<String> tratarRetornoAutenticacao(
			@Parameter(description = "Código de autorização enviado pelo HubSpot")
			@RequestParam(name = "code", required = false) String codigo,
			@Parameter(description = "Erro enviado pelo HubSpot quando a autorização falha")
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
