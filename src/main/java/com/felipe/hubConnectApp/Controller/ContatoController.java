package com.felipe.hubConnectApp.Controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

import com.felipe.hubConnectApp.DTO.ContatoDTO;
import com.felipe.hubConnectApp.Service.HubSpotOAuthService;

@RestController
@RequestMapping("/contatos")
public class ContatoController {

	private static final String URL_CONTATOS = "https://api.hubapi.com/crm/v3/objects/contacts";

	private final HubSpotOAuthService oauthService;
	private final RestTemplate restTemplate = new RestTemplate();

	public ContatoController(HubSpotOAuthService oauthService) {
		this.oauthService = oauthService;
	}

	/** ENDPOINT: Criação de Contatos **/
	@PostMapping("/criar")
	public ResponseEntity<String> criarContato(@RequestBody ContatoDTO contato) {
		Map<String, String> propriedades = new HashMap<>();
		adicionarSePreenchido(propriedades, "firstname", contato.getFirstname());
		adicionarSePreenchido(propriedades, "lastname", contato.getLastname());
		adicionarSePreenchido(propriedades, "email", contato.getEmail());
		adicionarSePreenchido(propriedades, "phone", contato.getPhone());

		if (propriedades.isEmpty()) {
			return ResponseEntity.badRequest().body("Informe ao menos um campo do contato.");
		}

		String token;
		try {
			token = oauthService.obterTokenValido();
		} catch (IllegalStateException e) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
		} catch (HttpStatusCodeException e) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
					.body("Não foi possível renovar o token. Acesse /auth/url para autenticar novamente.");
		}

		HttpHeaders headers = new HttpHeaders();
		headers.setBearerAuth(token);
		headers.setContentType(MediaType.APPLICATION_JSON);

		HttpEntity<Map<String, Object>> entity = new HttpEntity<>(Map.of("properties", propriedades), headers);

		try {
			ResponseEntity<String> resposta = restTemplate.exchange(URL_CONTATOS, HttpMethod.POST, entity,
					String.class);
			return ResponseEntity.status(resposta.getStatusCode()).body(resposta.getBody());
		} catch (HttpStatusCodeException e) {
			if (e.getStatusCode() == HttpStatus.TOO_MANY_REQUESTS) {
				return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
						.body("Rate limit atingido. Tente novamente mais tarde.");
			}
			// Repassa o status e a mensagem do HubSpot (ex.: 409 contato já existe, 400 dados inválidos)
			return ResponseEntity.status(e.getStatusCode()).body(e.getResponseBodyAsString());
		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body("Erro ao criar contato: " + e.getMessage());
		}
	}

	private static void adicionarSePreenchido(Map<String, String> propriedades, String chave, String valor) {
		if (valor != null && !valor.isBlank()) {
			propriedades.put(chave, valor.trim());
		}
	}
}
