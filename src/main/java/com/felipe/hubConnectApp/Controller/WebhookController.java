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

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/webhook")
@Tag(name = "Webhooks", description = "Recebimento de eventos enviados pelo HubSpot")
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
	@Operation(summary = "Recebe webhook de criação de contato", description = "Aceita o array de eventos das assinaturas de webhook do app ou o objeto enviado pela ação \"Enviar um webhook\" de um fluxo de trabalho.")
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(
			mediaType = "application/json",
			examples = {
				@ExampleObject(name = "Assinatura do app (array de eventos)", value = """
						[{"eventId": 100, "subscriptionId": 200, "portalId": 300, "appId": 400,
						  "occurredAt": 1734180000000, "subscriptionType": "contact.creation",
						  "attemptNumber": 0, "objectId": 123456, "changeSource": "CRM"}]"""),
				@ExampleObject(name = "Fluxo de trabalho (objeto do contato)", value = """
						{"hs_object_id": 123456, "email": "felipe@example.com", "firstname": "Felipe"}""")
			}))
	@ApiResponse(responseCode = "200", description = "Webhook processado")
	@ApiResponse(responseCode = "400", description = "Payload vazio ou em formato não suportado")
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
