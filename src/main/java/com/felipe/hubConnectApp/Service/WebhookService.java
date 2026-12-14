package com.felipe.hubConnectApp.Service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.felipe.hubConnectApp.DTO.WebhookContatoCriadoDTO;
import com.felipe.hubConnectApp.Exception.RequisicaoInvalidaException;

/** Interpreta os webhooks de contato do HubSpot, nos formatos de assinatura do app ou de fluxo de trabalho. */
@Service
public class WebhookService {

	private static final Logger logger = LoggerFactory.getLogger(WebhookService.class);

	private final ObjectMapper objectMapper;

	public WebhookService(ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
	}

	/** Decide o formato pelo JSON: array = eventos de assinatura do app; objeto = ação de fluxo de trabalho. */
	public void processarPayload(String corpo) {
		JsonNode payload;
		try {
			payload = objectMapper.readTree(corpo);
		} catch (JsonProcessingException e) {
			throw new RequisicaoInvalidaException("Corpo do webhook não é um JSON válido.");
		}

		if (payload == null || payload.isNull() || payload.isEmpty()) {
			throw new RequisicaoInvalidaException("Nenhum evento recebido.");
		}

		if (payload.isArray()) {
			processarEventosContato(objectMapper.convertValue(payload,
					new TypeReference<List<WebhookContatoCriadoDTO>>() {
					}));
		} else if (payload.isObject()) {
			processarWebhookFluxoDeTrabalho(payload);
		} else {
			throw new RequisicaoInvalidaException("Formato de payload não suportado.");
		}
	}

	private void processarEventosContato(List<WebhookContatoCriadoDTO> eventos) {
		for (WebhookContatoCriadoDTO evento : eventos) {
			String subscriptionType = evento.getSubscriptionType();

			if ("contact.creation".equalsIgnoreCase(subscriptionType)) {
				logger.info("Recebido evento de criação de contato. ID do contato: {}", evento.getObjectId());
			} else {
				logger.debug("Evento ignorado (tipo diferente de contact.creation): {}", subscriptionType);
			}
		}
	}

	/** Procura o ID do contato nos campos usados pelas versões nova e legada dos fluxos de trabalho. */
	private void processarWebhookFluxoDeTrabalho(JsonNode payload) {
		String idContato = primeiroValor(payload, "objectId", "hs_object_id", "vid");
		if (idContato == null) {
			idContato = primeiroValor(payload.path("properties").path("hs_object_id"), "value");
		}
		logger.info("Recebido webhook de fluxo de trabalho para contato. ID do contato: {}",
				idContato != null ? idContato : "não informado");
	}

	private static String primeiroValor(JsonNode no, String... campos) {
		for (String campo : campos) {
			JsonNode valor = no.get(campo);
			if (valor != null && !valor.isNull() && !valor.isContainerNode()) {
				return valor.asText();
			}
		}
		return null;
	}
}
