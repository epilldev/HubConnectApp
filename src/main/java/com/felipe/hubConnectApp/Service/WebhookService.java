package com.felipe.hubConnectApp.Service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.felipe.hubConnectApp.DTO.WebhookContatoCriadoDTO;

@Service
public class WebhookService {

	private static final Logger logger = LoggerFactory.getLogger(WebhookService.class);

	public void processarEventosContato(List<WebhookContatoCriadoDTO> eventos) {
		if (eventos == null || eventos.isEmpty()) {
			throw new IllegalArgumentException("Nenhum evento recebido.");
		}

		for (WebhookContatoCriadoDTO evento : eventos) {
			String subscriptionType = evento.getSubscriptionType();

			if ("contact.creation".equalsIgnoreCase(subscriptionType)) {
				Long objectId = evento.getObjectId();

				logger.info("Recebido evento de criação de contato. ID do contato: {}", objectId);

			} else {
				logger.debug("Evento ignorado (tipo diferente de contact.creation): {}", subscriptionType);
			}
		}
	}
}
