package com.felipe.hubConnectApp.Service;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.felipe.hubConnectApp.Exception.AssinaturaInvalidaException;

import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.HttpServletRequest;

/** Garante que o webhook veio do HubSpot conferindo a assinatura v3 (HMAC-SHA256), ou v1/v2 em integrações antigas. */
@Service
public class HubSpotAssinaturaService {

	private static final Logger logger = LoggerFactory.getLogger(HubSpotAssinaturaService.class);

	public static final String HEADER_ASSINATURA_V3 = "X-HubSpot-Signature-v3";
	public static final String HEADER_TIMESTAMP = "X-HubSpot-Request-Timestamp";
	public static final String HEADER_ASSINATURA = "X-HubSpot-Signature";
	public static final String HEADER_VERSAO_ASSINATURA = "X-HubSpot-Signature-Version";

	/** Caracteres que o HubSpot exige decodificar na URI antes de calcular a assinatura v3 **/
	private static final Map<String, String> CARACTERES_DECODIFICADOS = new LinkedHashMap<>();

	static {
		CARACTERES_DECODIFICADOS.put("%3A", ":");
		CARACTERES_DECODIFICADOS.put("%2F", "/");
		CARACTERES_DECODIFICADOS.put("%3F", "?");
		CARACTERES_DECODIFICADOS.put("%40", "@");
		CARACTERES_DECODIFICADOS.put("%21", "!");
		CARACTERES_DECODIFICADOS.put("%24", "$");
		CARACTERES_DECODIFICADOS.put("%27", "'");
		CARACTERES_DECODIFICADOS.put("%28", "(");
		CARACTERES_DECODIFICADOS.put("%29", ")");
		CARACTERES_DECODIFICADOS.put("%2A", "*");
		CARACTERES_DECODIFICADOS.put("%2C", ",");
		CARACTERES_DECODIFICADOS.put("%3B", ";");
	}

	@Value("${hubspot.client.secret}")
	private String clientSecret;

	@Value("${hubspot.webhook.validar-assinatura:true}")
	private boolean validacaoHabilitada;

	@Value("${hubspot.webhook.url-base-publica:}")
	private String urlBasePublica;

	@Value("${hubspot.webhook.tolerancia-timestamp-ms:300000}")
	private long toleranciaTimestampMs;

	@PostConstruct
	void avisarSeDesabilitada() {
		if (!validacaoHabilitada) {
			logger.warn("Validação de assinatura dos webhooks DESABILITADA: use apenas em testes locais.");
		}
	}

	/** Lança AssinaturaInvalidaException se a requisição não trouxer uma assinatura válida do HubSpot. */
	public void validar(HttpServletRequest request, String corpo) {
		if (!validacaoHabilitada) {
			return;
		}
		if (clientSecret == null || clientSecret.isBlank()) {
			throw new AssinaturaInvalidaException("Client secret não configurado; impossível validar o webhook.");
		}

		String metodo = request.getMethod();
		String uri = montarUriAssinada(request);

		String assinaturaV3 = request.getHeader(HEADER_ASSINATURA_V3);
		if (assinaturaV3 != null) {
			validarV3(assinaturaV3, request.getHeader(HEADER_TIMESTAMP), metodo, uri, corpo);
			return;
		}

		String assinatura = request.getHeader(HEADER_ASSINATURA);
		if (assinatura == null) {
			throw new AssinaturaInvalidaException("Assinatura do HubSpot ausente.");
		}
		String versao = request.getHeader(HEADER_VERSAO_ASSINATURA);
		String esperada = switch (versao == null ? "v1" : versao.toLowerCase(Locale.ROOT)) {
			case "v1" -> sha256Hex(clientSecret + corpo);
			case "v2" -> sha256Hex(clientSecret + metodo + uri + corpo);
			default -> throw new AssinaturaInvalidaException("Versão de assinatura não suportada: " + versao);
		};
		comparar(assinatura.toLowerCase(Locale.ROOT), esperada);
	}

	/** v3: Base64 do HMAC-SHA256 de método + URI + corpo + timestamp; recusa timestamps fora da tolerância (replay). */
	private void validarV3(String assinatura, String timestamp, String metodo, String uri, String corpo) {
		long momentoEnvio;
		try {
			momentoEnvio = Long.parseLong(timestamp);
		} catch (NumberFormatException e) {
			throw new AssinaturaInvalidaException("Timestamp do webhook ausente ou inválido.");
		}
		if (Math.abs(System.currentTimeMillis() - momentoEnvio) > toleranciaTimestampMs) {
			throw new AssinaturaInvalidaException("Timestamp do webhook fora da tolerância.");
		}

		comparar(assinatura, hmacSha256Base64(metodo + uri + corpo + timestamp));
	}

	/** Reconstrói a URL que o HubSpot assinou, usando a URL pública quando a app está atrás de túnel ou proxy. */
	private String montarUriAssinada(HttpServletRequest request) {
		String uri = (urlBasePublica == null || urlBasePublica.isBlank())
				? request.getRequestURL().toString()
				: urlBasePublica.replaceAll("/+$", "") + request.getRequestURI();
		if (request.getQueryString() != null) {
			uri += "?" + request.getQueryString();
		}
		for (Map.Entry<String, String> caractere : CARACTERES_DECODIFICADOS.entrySet()) {
			uri = uri.replace(caractere.getKey(), caractere.getValue())
					.replace(caractere.getKey().toLowerCase(Locale.ROOT), caractere.getValue());
		}
		return uri;
	}

	/** Compara em tempo constante, para não vazar informação da assinatura pelo tempo de resposta. */
	private void comparar(String recebida, String esperada) {
		if (!MessageDigest.isEqual(recebida.getBytes(StandardCharsets.UTF_8),
				esperada.getBytes(StandardCharsets.UTF_8))) {
			throw new AssinaturaInvalidaException("Assinatura do webhook inválida.");
		}
	}

	private String hmacSha256Base64(String conteudo) {
		try {
			Mac mac = Mac.getInstance("HmacSHA256");
			mac.init(new SecretKeySpec(clientSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
			return Base64.getEncoder().encodeToString(mac.doFinal(conteudo.getBytes(StandardCharsets.UTF_8)));
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("HMAC-SHA256 indisponível", e);
		}
	}

	private static String sha256Hex(String conteudo) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			return HexFormat.of().formatHex(digest.digest(conteudo.getBytes(StandardCharsets.UTF_8)));
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("SHA-256 indisponível", e);
		}
	}
}
