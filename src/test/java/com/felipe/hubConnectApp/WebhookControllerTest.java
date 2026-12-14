package com.felipe.hubConnectApp;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Testa o recebimento de webhooks e a validação das assinaturas v1 e v3 do HubSpot. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WebhookControllerTest {

	private static final String SECRET = "segredo";
	private static final String URI = "http://localhost/webhook/contato";
	private static final String EVENTOS = "[{\"subscriptionType\":\"contact.creation\",\"objectId\":123,\"eventId\":1}]";

	@Autowired
	private MockMvc mockMvc;

	/** Envia o webhook com a assinatura v3 e o timestamp informados. */
	private ResultActions enviarComV3(String corpo, long timestamp, String assinatura) throws Exception {
		return mockMvc.perform(post("/webhook/contato").contentType(MediaType.APPLICATION_JSON).content(corpo)
				.header("X-HubSpot-Signature-v3", assinatura)
				.header("X-HubSpot-Request-Timestamp", String.valueOf(timestamp)));
	}

	/** Envia o webhook assinado corretamente com o horário atual. */
	private ResultActions enviarAssinadoV3(String corpo) throws Exception {
		long agora = System.currentTimeMillis();
		return enviarComV3(corpo, agora, assinarV3(corpo, agora));
	}

	/** Calcula a assinatura v3 como o HubSpot: HMAC-SHA256 em Base64 de método + URI + corpo + timestamp. */
	private static String assinarV3(String corpo, long timestamp) throws Exception {
		Mac mac = Mac.getInstance("HmacSHA256");
		mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
		byte[] hmac = mac.doFinal(("POST" + URI + corpo + timestamp).getBytes(StandardCharsets.UTF_8));
		return Base64.getEncoder().encodeToString(hmac);
	}

	/** Array de eventos com assinatura v3 válida é aceito. */
	@Test
	void aceitaArrayDeEventosAssinado() throws Exception {
		enviarAssinadoV3(EVENTOS).andExpect(status().isOk());
	}

	/** Objeto de fluxo de trabalho com assinatura v3 válida é aceito. */
	@Test
	void aceitaObjetoDeFluxoDeTrabalhoAssinado() throws Exception {
		enviarAssinadoV3("{\"hs_object_id\":123,\"email\":\"ana@example.com\"}").andExpect(status().isOk());
	}

	/** A assinatura legada v1 (SHA-256 de secret + corpo) também é aceita. */
	@Test
	void aceitaAssinaturaV1() throws Exception {
		String assinatura = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
				.digest((SECRET + EVENTOS).getBytes(StandardCharsets.UTF_8)));

		mockMvc.perform(post("/webhook/contato").contentType(MediaType.APPLICATION_JSON).content(EVENTOS)
				.header("X-HubSpot-Signature", assinatura)
				.header("X-HubSpot-Signature-Version", "v1"))
				.andExpect(status().isOk());
	}

	/** Webhook sem nenhuma assinatura é recusado com 401. */
	@Test
	void recusaWebhookSemAssinatura() throws Exception {
		mockMvc.perform(post("/webhook/contato").contentType(MediaType.APPLICATION_JSON).content(EVENTOS))
				.andExpect(status().isUnauthorized());
	}

	/** Assinatura calculada sobre outro conteúdo é recusada com 401. */
	@Test
	void recusaAssinaturaInvalida() throws Exception {
		long agora = System.currentTimeMillis();
		enviarComV3(EVENTOS, agora, assinarV3("[]", agora)).andExpect(status().isUnauthorized());
	}

	/** Corpo adulterado depois de assinado é recusado com 401. */
	@Test
	void recusaCorpoAlteradoAposAssinatura() throws Exception {
		long agora = System.currentTimeMillis();
		String adulterado = EVENTOS.replace("123", "999");
		enviarComV3(adulterado, agora, assinarV3(EVENTOS, agora)).andExpect(status().isUnauthorized());
	}

	/** Timestamp de 10 minutos atrás é recusado mesmo com assinatura correta (proteção contra replay). */
	@Test
	void recusaTimestampAntigoMesmoComAssinaturaCorreta() throws Exception {
		long dezMinutosAtras = System.currentTimeMillis() - 10 * 60 * 1000;
		enviarComV3(EVENTOS, dezMinutosAtras, assinarV3(EVENTOS, dezMinutosAtras))
				.andExpect(status().isUnauthorized());
	}

	/** Webhook assinado mas sem eventos é recusado com 400. */
	@Test
	void arrayVazioAssinadoRetorna400() throws Exception {
		enviarAssinadoV3("[]").andExpect(status().isBadRequest());
	}

	/** Webhook assinado com corpo que não é JSON é recusado com 400. */
	@Test
	void corpoQueNaoEJsonRetorna400() throws Exception {
		enviarAssinadoV3("isto nao e json").andExpect(status().isBadRequest());
	}
}
