package com.felipe.hubConnectApp.Service;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.felipe.hubConnectApp.DTO.ContatoDTO;
import com.felipe.hubConnectApp.Exception.RequisicaoInvalidaException;

/** Regras de criação de contatos: valida os dados e envia ao CRM do HubSpot pelo HubSpotApiClient. */
@Service
public class HubSpotContatoService {

	private static final String CAMINHO_CONTATOS = "/crm/v3/objects/contacts";

	private final HubSpotApiClient apiClient;

	public HubSpotContatoService(HubSpotApiClient apiClient) {
		this.apiClient = apiClient;
	}

	/** Envia ao HubSpot só os campos preenchidos; recusa o contato se nenhum campo vier preenchido. */
	public ResponseEntity<String> criarContato(ContatoDTO contato) {
		Map<String, String> propriedades = new HashMap<>();
		adicionarSePreenchido(propriedades, "firstname", contato.getFirstname());
		adicionarSePreenchido(propriedades, "lastname", contato.getLastname());
		adicionarSePreenchido(propriedades, "email", contato.getEmail());
		adicionarSePreenchido(propriedades, "phone", contato.getPhone());

		if (propriedades.isEmpty()) {
			throw new RequisicaoInvalidaException("Informe ao menos um campo do contato.");
		}

		return apiClient.post(CAMINHO_CONTATOS, Map.of("properties", propriedades));
	}

	private static void adicionarSePreenchido(Map<String, String> propriedades, String chave, String valor) {
		if (valor != null && !valor.isBlank()) {
			propriedades.put(chave, valor.trim());
		}
	}
}
