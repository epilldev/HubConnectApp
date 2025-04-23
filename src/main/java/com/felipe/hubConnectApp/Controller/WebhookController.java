package com.felipe.hubConnectApp.Controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.felipe.hubConnectApp.DTO.WebhookContatoCriadoDTO;
import com.felipe.hubConnectApp.Service.WebhookService;

@RestController
@RequestMapping("/webhook")
public class WebhookController {

	private final WebhookService webhookService;

	public WebhookController(WebhookService webhookService) {
		this.webhookService = webhookService;
	}

	@PostMapping("/contato")
	public ResponseEntity<Void> receberWebhookContato(@RequestBody List<WebhookContatoCriadoDTO> eventos) {
		try {
			webhookService.processarEventosContato(eventos);
			return ResponseEntity.ok().build();
		} catch (IllegalArgumentException e) {

			return ResponseEntity.badRequest().build();
		} catch (Exception e) {

			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
		}
	}
}
