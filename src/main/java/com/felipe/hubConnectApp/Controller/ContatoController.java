package com.felipe.hubConnectApp.Controller;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.felipe.hubConnectApp.DTO.ContatoDTO;
import com.felipe.hubConnectApp.Service.HubSpotContatoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

/** Endpoint de criação de contatos; as regras e a chamada ao HubSpot ficam no HubSpotContatoService. */
@RestController
@RequestMapping("/contatos")
@Tag(name = "Contatos", description = "Criação de contatos no CRM do HubSpot")
public class ContatoController {

	private final HubSpotContatoService contatoService;

	public ContatoController(HubSpotContatoService contatoService) {
		this.contatoService = contatoService;
	}

	@Operation(summary = "Cria um contato no HubSpot", description = "Envia ao HubSpot apenas os campos preenchidos. Exige que a aplicação já tenha sido autorizada via OAuth. Em caso de rate limit, a chamada é repetida automaticamente antes de devolver 429.")
	@ApiResponse(responseCode = "201", description = "Contato criado; corpo com a resposta do HubSpot")
	@ApiResponse(responseCode = "400", description = "Nenhum campo informado ou dados rejeitados pelo HubSpot")
	@ApiResponse(responseCode = "401", description = "Aplicação não autorizada ou token não pôde ser renovado")
	@ApiResponse(responseCode = "409", description = "Contato com este e-mail já existe no HubSpot")
	@ApiResponse(responseCode = "429", description = "Rate limit do HubSpot persistiu após as novas tentativas; ver header Retry-After")
	@PostMapping("/criar")
	public ResponseEntity<String> criarContato(@RequestBody ContatoDTO contato) {
		ResponseEntity<String> resposta = contatoService.criarContato(contato);
		return ResponseEntity.status(resposta.getStatusCode())
				.contentType(MediaType.APPLICATION_JSON)
				.body(resposta.getBody());
	}
}
