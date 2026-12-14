package com.felipe.hubConnectApp.Service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.felipe.hubConnectApp.DTO.WebhookContatoCriadoDTO;

@Service
public class WebhookService {

	private static final Logger logger = LoggerFactory.getLogger(WebhookService.class);

	private final ObjectMapper objectMapper;

	public WebhookService(ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
	}

	public void processarPayload(JsonNode payload) {
		if (payload == null || payload.isNull() || payload.isEmpty()) {
			throw new IllegalArgumentException("Nenhum evento recebido.");
		}

		if (payload.isArray()) {
			List<WebhookContatoCriadoDTO> eventos = objectMapper.convertValue(payload,
					new TypeReference<List<WebhookContatoCriadoDTO>>() {
					});
			processarEventosContato(eventos);
		} else if (payload.isObject()) {
			processarWebhookFluxoDeTrabalho(payload);
		} else {
			throw new IllegalArgumentException("Formato de payload não suportado.");
		}
	}

	/** Eventos das assinaturas de webhook do app (array de eventos) **/
	public void processarEventosContato(List<WebhookContatoCriadoDTO> eventos) {
		if (eventos == null || eventos.isEmpty()) {
			throw new IllegalArgumentException("Nenhum evento recebido.");
		}

		for (WebhookContatoCriadoDTO evento : eventos) {
			String subscriptionType = evento.getSubscriptionType();

			if ("contact.creation".equalsIgnoreCase(subscriptionType)) {
				logger.info("Recebido evento de criação de contato. ID do contato: {}", evento.getObjectId());
			} else {
				logger.debug("Evento ignorado (tipo diferente de contact.creation): {}", subscriptionType);
			}
		}
	}

	/** Ação "Enviar um webhook" de fluxo de trabalho (objeto com os dados do contato) **/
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
