package com.felipe.hubConnectApp.Controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.databind.JsonNode;
import com.felipe.hubConnectApp.Service.WebhookService;

@RestController
@RequestMapping("/webhook")
public class WebhookController {

	private static final Logger logger = LoggerFactory.getLogger(WebhookController.class);

	private final WebhookService webhookService;

	public WebhookController(WebhookService webhookService) {
		this.webhookService = webhookService;
	}

	/**
	 * Aceita tanto o array de eventos das assinaturas de webhook do app quanto o
	 * objeto único enviado pela ação "Enviar um webhook" dos fluxos de trabalho.
	 **/
	@PostMapping("/contato")
	public ResponseEntity<Void> receberWebhookContato(@RequestBody JsonNode payload) {
		try {
			webhookService.processarPayload(payload);
			return ResponseEntity.ok().build();
		} catch (IllegalArgumentException e) {
			logger.warn("Webhook inválido: {}", e.getMessage());
			return ResponseEntity.badRequest().build();
		} catch (Exception e) {
			logger.error("Erro ao processar webhook", e);
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
		}
	}
}
