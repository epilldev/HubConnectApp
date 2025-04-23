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
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import com.felipe.hubConnectApp.DTO.ContatoDTO;
import com.felipe.hubConnectApp.Repository.TokenStorage;

@RestController
@RequestMapping("/contatos")
public class ContatoController {

	/** ENDPOINT: Criação de Contatos **/
	@PostMapping("/criar")
	public ResponseEntity<String> criarContato(@RequestBody ContatoDTO contato) {
		if (TokenStorage.tokenExpirado()) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Token expirado.");
		}

		String url = "https://api.hubapi.com/crm/v3/objects/contacts";
		String token = TokenStorage.getAccessToken();

		HttpHeaders headers = new HttpHeaders();
		headers.setBearerAuth(token);
		headers.setContentType(MediaType.APPLICATION_JSON);

		Map<String, Object> propriedades = new HashMap<>();
		propriedades.put("properties", Map.of("firstname", contato.getFirstname(), "lastname", contato.getLastname(),
				"email", contato.getEmail(), "phone", contato.getPhone()));

		HttpEntity<Map<String, Object>> entity = new HttpEntity<>(propriedades, headers);

		RestTemplate restTemplate = new RestTemplate();
		try {
			ResponseEntity<String> resposta = restTemplate.exchange(url, HttpMethod.POST, entity, String.class);
			return ResponseEntity.status(resposta.getStatusCode()).body(resposta.getBody());
		} catch (HttpClientErrorException.TooManyRequests e) {
			return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
					.body("Rate limit atingido. Tente novamente mais tarde.");
		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body("Erro ao criar contato: " + e.getMessage());
		}
	}
}
