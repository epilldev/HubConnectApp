package com.felipe.hubConnectApp.Controller;

import java.net.URI;
import java.time.Duration;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.felipe.hubConnectApp.Service.HubSpotOAuthService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;

/** Endpoints do fluxo OAuth 2.0; o state anti-CSRF viaja num cookie HttpOnly e é conferido no callback. */
@RestController
@RequestMapping("/auth")
@Tag(name = "Autenticação", description = "Fluxo OAuth 2.0 (Authorization Code) com o HubSpot")
public class AuthController {

	static final String COOKIE_STATE = "hubspot_oauth_state";
	private static final Duration VALIDADE_STATE = Duration.ofMinutes(10);

	private final HubSpotOAuthService oauthService;

	public AuthController(HubSpotOAuthService oauthService) {
		this.oauthService = oauthService;
	}

	@Operation(summary = "Inicia a autenticação", description = "Redireciona o navegador para a tela de autorização do HubSpot. Abra este endpoint diretamente no navegador.")
	@ApiResponse(responseCode = "302", description = "Redirecionamento para o HubSpot")
	@GetMapping("/login")
	public ResponseEntity<Void> login(HttpServletRequest request) {
		String state = oauthService.gerarState();
		return ResponseEntity.status(HttpStatus.FOUND)
				.location(URI.create(oauthService.montarUrlAutorizacao(state)))
				.header(HttpHeaders.SET_COOKIE, cookieState(state, VALIDADE_STATE, request))
				.build();
	}

	@Operation(summary = "Gera a URL de autorização", description = "Retorna a URL do HubSpot para autorizar a aplicação. Ela só funciona no mesmo navegador que chamou este endpoint, pois o state fica num cookie.")
	@ApiResponse(responseCode = "200", description = "URL de autorização")
	@GetMapping("/url")
	public ResponseEntity<String> getAuthUrl(HttpServletRequest request) {
		String state = oauthService.gerarState();
		return ResponseEntity.ok()
				.header(HttpHeaders.SET_COOKIE, cookieState(state, VALIDADE_STATE, request))
				.body(oauthService.montarUrlAutorizacao(state));
	}

	@Operation(summary = "Callback do OAuth", description = "Chamado pelo HubSpot após a autorização; confere o state e troca o código por access e refresh token. Não é chamado manualmente.")
	@ApiResponse(responseCode = "200", description = "Autenticação concluída")
	@ApiResponse(responseCode = "400", description = "State inválido, código ausente ou autorização negada")
	@ApiResponse(responseCode = "500", description = "Falha ao trocar o código por token")
	@GetMapping("/callback")
	public ResponseEntity<String> tratarRetornoAutenticacao(
			@Parameter(description = "Código de autorização enviado pelo HubSpot")
			@RequestParam(name = "code", required = false) String codigo,
			@Parameter(description = "Erro enviado pelo HubSpot quando a autorização falha")
			@RequestParam(name = "error", required = false) String erro,
			@Parameter(description = "State emitido por /auth/login ou /auth/url, devolvido pelo HubSpot")
			@RequestParam(name = "state", required = false) String state,
			@Parameter(hidden = true)
			@CookieValue(name = COOKIE_STATE, required = false) String stateEsperado,
			HttpServletRequest request) {

		// O state é de uso único: o cookie é apagado em qualquer resposta do callback
		String apagarCookie = cookieState("", Duration.ZERO, request);

		if (erro != null) {
			return ResponseEntity.badRequest().header(HttpHeaders.SET_COOKIE, apagarCookie)
					.body("Erro ao autenticar: " + erro);
		}

		if (!oauthService.stateValido(state, stateEsperado)) {
			return ResponseEntity.badRequest().header(HttpHeaders.SET_COOKIE, apagarCookie)
					.body("Parâmetro state ausente ou inválido. Inicie a autenticação novamente por /auth/login.");
		}

		if (codigo == null || codigo.isBlank()) {
			return ResponseEntity.badRequest().header(HttpHeaders.SET_COOKIE, apagarCookie)
					.body("Código de autorização ausente ou inválido.");
		}

		oauthService.trocarCodigoPorToken(codigo);
		return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, apagarCookie)
				.body("Autenticação concluída. A aplicação já pode criar contatos no HubSpot.");
	}

	/** SameSite=Lax permite o envio do cookie no redirecionamento do HubSpot de volta ao callback. */
	private static String cookieState(String valor, Duration validade, HttpServletRequest request) {
		return ResponseCookie.from(COOKIE_STATE, valor)
				.httpOnly(true)
				.secure(request.isSecure())
				.sameSite("Lax")
				.path("/auth")
				.maxAge(validade)
				.build()
				.toString();
	}
}
