package com.felipe.hubConnectApp.Controller;

import java.nio.charset.StandardCharsets;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.felipe.hubConnectApp.Service.HubSpotAssinaturaService;
import com.felipe.hubConnectApp.Service.WebhookService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;

/** Recebe webhooks do HubSpot; lê o corpo bruto porque a assinatura é calculada sobre os bytes exatos enviados. */
@RestController
@RequestMapping("/webhook")
@Tag(name = "Webhooks", description = "Recebimento de eventos enviados pelo HubSpot")
public class WebhookController {

	private final WebhookService webhookService;
	private final HubSpotAssinaturaService assinaturaService;

	public WebhookController(WebhookService webhookService, HubSpotAssinaturaService assinaturaService) {
		this.webhookService = webhookService;
		this.assinaturaService = assinaturaService;
	}

	@Operation(summary = "Recebe webhook de criação de contato", description = "Exige assinatura do HubSpot (header X-HubSpot-Signature-v3 com X-HubSpot-Request-Timestamp, ou X-HubSpot-Signature v1/v2). Aceita o array de eventos das assinaturas do app ou o objeto enviado pela ação \"Enviar um webhook\" de um fluxo de trabalho.")
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(
			mediaType = "application/json",
			schema = @Schema(type = "object", description = "Payload JSON do HubSpot (array de eventos ou objeto do contato)"),
			examples = {
				@ExampleObject(name = "Assinatura do app (array de eventos)", value = """
						[{"eventId": 100, "subscriptionId": 200, "portalId": 300, "appId": 400,
						  "occurredAt": 1734180000000, "subscriptionType": "contact.creation",
						  "attemptNumber": 0, "objectId": 123456, "changeSource": "CRM"}]"""),
				@ExampleObject(name = "Fluxo de trabalho (objeto do contato)", value = """
						{"hs_object_id": 123456, "email": "felipe@example.com", "firstname": "Felipe"}""")
			}))
	@ApiResponse(responseCode = "200", description = "Webhook processado")
	@ApiResponse(responseCode = "400", description = "Payload vazio, inválido ou em formato não suportado")
	@ApiResponse(responseCode = "401", description = "Assinatura ausente, inválida ou com timestamp expirado")
	@PostMapping("/contato")
	public ResponseEntity<Void> receberWebhookContato(@RequestBody byte[] corpo, HttpServletRequest request) {
		String json = new String(corpo, StandardCharsets.UTF_8);
		assinaturaService.validar(request, json);
		webhookService.processarPayload(json);
		return ResponseEntity.ok().build();
	}
}
